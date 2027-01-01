/**
 * Admin Dashboard page component (`/admin`).
 *
 * Lets administrators:
 * 1. Browse, search, inspect, enable/disable, promote/demote, and delete users.
 * 2. Moderate user-generated content (trips, chat messages, discussions, replies)
 *    by filtering and hiding/restoring items.
 *
 * Uses Angular Signals (`signal`, `computed`) so the HTML template updates
 * automatically whenever any state changes.
 */

import { Dialog } from '@angular/cdk/dialog';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable, Subscription } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { NotificationService } from '@/core/services/notification.service';
import { Badge } from '@/shared/components/badge/badge';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { AdminApi } from '../../admin-api.service';
import { ADMIN_TRANSLATIONS, AdminErrorKey } from '../../i18n/admin.i18n';
import {
  AdminPanelMode,
  AdminTab,
  AdminUser,
  MODERATION_TYPES,
  ModerationFilter,
  ModerationItem,
  ModerationType,
  Role,
} from '../../models/admin.model';

const PAGE_SIZE = 20;

@Component({
  selector: 'app-admin',
  imports: [Badge, DatePipe, TranslocoDirective],
  templateUrl: './admin.html',
})
export class Admin implements OnInit, OnDestroy {
  private readonly api = inject(AdminApi);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(Dialog);
  private readonly language = inject(LanguageService);
  private readonly notifications = inject(NotificationService);

  private currentRequest?: Subscription;

  readonly activeTab = signal<AdminTab>('users');
  readonly page = signal(0);
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);
  readonly search = signal('');

  readonly users = signal<AdminUser[]>([]);
  readonly moderationItems = signal<ModerationItem[]>([]);
  readonly moderationType = signal<ModerationType>('TRIP');
  readonly moderationFilter = signal<ModerationFilter>('all');
  readonly moderationTypes = MODERATION_TYPES;
  readonly moderationFilters: readonly ModerationFilter[] = ['all', 'visible', 'hidden'];

  readonly loading = signal(true);
  readonly busyId = signal<string | null>(null);
  readonly selectedUser = signal<AdminUser | null>(null);
  readonly panelMode = signal<AdminPanelMode>(null);

  readonly skeletons = Array.from({ length: 4 });

  /** ID of the currently signed-in admin (used to prevent self-disable/self-demote/self-delete). */
  readonly currentUserId = computed(() => this.auth.currentUser()?.id ?? null);

  readonly copy = computed(
    () => ADMIN_TRANSLATIONS[this.language.locale()] ?? ADMIN_TRANSLATIONS.en,
  );

  private readonly errorKey = signal<AdminErrorKey | null>(null);

  readonly error = computed(() => {
    const key = this.errorKey();
    if (!key) {
      return null;
    }
    return this.copy().errors[key];
  });

  ngOnInit(): void {
    this.loadUsers();
  }

  ngOnDestroy(): void {
    this.currentRequest?.unsubscribe();
  }

  switchTab(tab: AdminTab): void {
    if (this.activeTab() === tab) {
      return;
    }
    this.activeTab.set(tab);
    this.errorKey.set(null);
    this.closePanel();
    this.loadCurrentTab(0);
  }

  refresh(): void {
    this.loadCurrentTab(this.page());
  }

  loadUsers(page = this.page()): void {
    this.startLoad(page, this.api.listUsers(page, PAGE_SIZE, this.search()), 'loadFailed', (res) => {
      this.users.set(res.content);
    });
  }

  loadModeration(page = this.page()): void {
    const filter = this.moderationFilter();
    let hidden: boolean | undefined;
    if (filter === 'hidden') {
      hidden = true;
    } else if (filter === 'visible') {
      hidden = false;
    }

    this.startLoad(
      page,
      this.api.listModeration(this.moderationType(), page, PAGE_SIZE, hidden),
      'moderationLoadFailed',
      (res) => {
        this.moderationItems.set(res.content);
      },
    );
  }

  applySearch(query: string): void {
    this.search.set(query);
    this.loadUsers(0);
  }

  clearSearch(): void {
    this.search.set('');
    this.loadUsers(0);
  }

  setModerationType(type: ModerationType): void {
    this.moderationType.set(type);
    this.loadModeration(0);
  }

  setModerationFilter(filter: ModerationFilter): void {
    this.moderationFilter.set(filter);
    this.loadModeration(0);
  }

  goToPage(nextPage: number): void {
    if (nextPage < 0 || nextPage >= this.totalPages()) {
      return;
    }
    this.loadCurrentTab(nextPage);
  }

  isSelf(user: AdminUser): boolean {
    return this.currentUserId() === user.id;
  }

  isEnabled(user: AdminUser): boolean {
    return user.enabled !== false;
  }

  isAdmin(user: AdminUser): boolean {
    return user.roles.includes('ADMIN');
  }

  viewUser(user: AdminUser): void {
    this.selectedUser.set(user);
    this.panelMode.set('details');
  }

  viewProfile(user: AdminUser): void {
    this.selectedUser.set(user);
    this.panelMode.set('profile');
  }

  closePanel(): void {
    this.selectedUser.set(null);
    this.panelMode.set(null);
  }

  /** Returns the uppercase first letter of the user's name or email for the fallback avatar. */
  userInitial(user: AdminUser): string {
    const label = user.displayName || user.email || '?';
    return label.charAt(0).toUpperCase();
  }

  headerCountLabel(): string {
    const count = this.totalElements();
    if (this.activeTab() === 'users') {
      return this.copy().usersCount(count);
    }
    return this.copy().moderationCount(count);
  }

  statusButtonLabel(user: AdminUser): string {
    const actions = this.copy().actions;
    if (this.busyId() === user.id) {
      return actions.updating;
    }
    return this.isEnabled(user) ? actions.disable : actions.enable;
  }

  moderationButtonLabel(item: ModerationItem): string {
    if (this.busyId() === item.id) {
      return this.copy().actions.updating;
    }
    const actions = this.copy().moderation.actions;
    return item.hiddenAt ? actions.restore : actions.hide;
  }

  toggleStatus(user: AdminUser): void {
    if (this.isSelf(user)) {
      return;
    }

    const nextEnabled = !this.isEnabled(user);
    const label = user.displayName || user.email;

    this.runMutation(
      user.id,
      this.api.updateStatus(user.id, nextEnabled),
      'updateStatusFailed',
      (updated) => {
        const nextUser = updated ?? { ...user, enabled: nextEnabled };
        this.syncUser(nextUser);

        const notifications = this.copy().notifications;
        const message = nextEnabled
          ? notifications.accountEnabled(label)
          : notifications.accountDisabled(label);
        this.notifications.success(message);
      },
    );
  }

  toggleAdminRole(user: AdminUser): void {
    if (this.isSelf(user)) {
      return;
    }

    const nextRoles: Role[] = this.isAdmin(user) ? ['USER'] : ['USER', 'ADMIN'];
    const label = user.displayName || user.email;

    this.runMutation(
      user.id,
      this.api.updateRoles(user.id, nextRoles),
      'updateRolesFailed',
      (updated) => {
        this.syncUser(updated);
        this.notifications.success(this.copy().notifications.rolesUpdated(label));
      },
    );
  }

  deleteUser(user: AdminUser): void {
    if (this.isSelf(user)) {
      return;
    }

    const label = user.displayName || user.email;
    const confirmCopy = this.copy().confirmDelete;
    const dialogRef = this.dialog.open(ConfirmDialogue, {
      data: {
        prompt: confirmCopy.prompt(label),
        confirm: confirmCopy.confirm,
        cancel: confirmCopy.cancel,
      },
    });

    dialogRef.closed.subscribe((confirmed) => {
      if (confirmed !== true) {
        return;
      }

      this.runMutation(user.id, this.api.deleteUser(user.id), 'deleteFailed', () => {
        const isLastOnPage = this.users().length === 1 && this.page() > 0;
        const nextPage = isLastOnPage ? this.page() - 1 : this.page();

        if (this.selectedUser()?.id === user.id) {
          this.closePanel();
        }
        this.notifications.success(this.copy().notifications.userDeleted(label));
        this.loadUsers(nextPage);
      });
    });
  }

  toggleModerationHidden(item: ModerationItem): void {
    const nextHidden = !item.hiddenAt;

    this.runMutation(
      item.id,
      this.api.setModerationHidden(item.type, item.id, nextHidden),
      'moderationUpdateFailed',
      () => {
        const notifications = this.copy().notifications;
        this.notifications.success(nextHidden ? notifications.contentHidden : notifications.contentRestored);
        this.loadModeration(this.page());
      },
    );
  }

  private loadCurrentTab(page: number): void {
    if (this.activeTab() === 'users') {
      this.loadUsers(page);
    } else {
      this.loadModeration(page);
    }
  }

  private startLoad<T extends { page: number; totalElements: number; totalPages: number }>(
    page: number,
    request$: Observable<T>,
    fallbackError: AdminErrorKey,
    onSuccess: (res: T) => void,
  ): void {
    this.currentRequest?.unsubscribe();
    this.page.set(page);
    this.loading.set(true);
    this.errorKey.set(null);

    this.currentRequest = request$.subscribe({
      next: (res) => {
        onSuccess(res);
        this.page.set(res.page);
        this.totalElements.set(res.totalElements);
        this.totalPages.set(res.totalPages);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.errorKey.set(this.readErrorKey(err, fallbackError));
        this.loading.set(false);
      },
    });
  }

  /**
   * Shared helper for row actions (PATCH / DELETE).
   * Locks that row's buttons via `busyId` and shows an error toast + banner if it fails.
   */
  private runMutation<T>(
    id: string,
    request$: Observable<T>,
    fallbackError: AdminErrorKey,
    onSuccess: (res: T) => void,
  ): void {
    this.busyId.set(id);
    this.errorKey.set(null);

    request$.subscribe({
      next: (res) => {
        this.busyId.set(null);
        onSuccess(res);
      },
      error: (err: unknown) => {
        const key = this.readErrorKey(err, fallbackError);
        this.busyId.set(null);
        this.errorKey.set(key);
        this.notifications.error(this.copy().errors[key]);
      },
    });
  }

  private syncUser(updated: AdminUser): void {
    this.users.update((list) => list.map((u) => (u.id === updated.id ? updated : u)));
    if (this.selectedUser()?.id === updated.id) {
      this.selectedUser.set(updated);
    }
  }

  private readErrorKey(err: unknown, fallback: AdminErrorKey): AdminErrorKey {
    if (!(err instanceof HttpErrorResponse)) {
      return fallback;
    }

    if (err.status === 401) {
      return 'unauthorized';
    }
    if (err.status === 403) {
      return 'forbidden';
    }
    if (err.status === 409) {
      const errorBody = err.error as { code?: string } | null;
      const code = errorBody?.code;
      if (code === 'ADMIN_SELF_LOCKOUT') {
        return 'selfLockout';
      }
      if (code === 'LAST_ADMIN_REQUIRED') {
        return 'lastAdminRequired';
      }
      return 'conflict';
    }

    return fallback;
  }
}
