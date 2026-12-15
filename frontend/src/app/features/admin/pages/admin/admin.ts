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

/** Number of rows requested per page from the backend. */
const PAGE_SIZE = 20;

@Component({
  selector: 'app-admin',
  imports: [Badge, DatePipe, TranslocoDirective],
  templateUrl: './admin.html',
})
export class Admin implements OnInit, OnDestroy {
  // Dependency injection using Angular's `inject()` helper.
  private readonly api = inject(AdminApi);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(Dialog);
  private readonly language = inject(LanguageService);
  private readonly notifications = inject(NotificationService);

  /** Tracks the active list HTTP subscription so we can cancel it when starting a new load or leaving the page. */
  private currentRequest?: Subscription;

  // --- Navigation and pagination state ---
  /** Which tab is currently visible ('users' or 'moderation'). */
  readonly activeTab = signal<AdminTab>('users');
  /** Zero-based page index currently loaded. */
  readonly page = signal(0);
  /** Total number of matching rows across all pages. */
  readonly totalElements = signal(0);
  /** Total number of pages available. */
  readonly totalPages = signal(0);
  /** Current search query string used in the Users tab. */
  readonly search = signal('');

  // --- Data and filter state ---
  /** Users displayed in the Users table. */
  readonly users = signal<AdminUser[]>([]);
  /** Content items displayed in the Moderation table. */
  readonly moderationItems = signal<ModerationItem[]>([]);
  /** Currently selected content type in the Moderation tab. */
  readonly moderationType = signal<ModerationType>('TRIP');
  /** Currently selected visibility filter in the Moderation tab. */
  readonly moderationFilter = signal<ModerationFilter>('all');
  /** Constant list of moderation content types for the template dropdown. */
  readonly moderationTypes = MODERATION_TYPES;
  /** Constant list of visibility filters for the template buttons. */
  readonly moderationFilters: readonly ModerationFilter[] = ['all', 'visible', 'hidden'];

  // --- UI loading and detail-panel state ---
  /** True while the main table data is being fetched. */
  readonly loading = signal(true);
  /** ID of the row currently running an action (disable, role update, delete, hide/restore). */
  readonly busyId = signal<string | null>(null);
  /** User currently shown in the bottom details/profile card, or `null` when closed. */
  readonly selectedUser = signal<AdminUser | null>(null);
  /** Controls whether the open panel shows quick profile info or full technical details. */
  readonly panelMode = signal<AdminPanelMode>(null);

  /** Placeholder array used to render 4 loading skeleton rows. */
  readonly skeletons = Array.from({ length: 4 });

  /** ID of the currently signed-in admin (used to prevent self-disable/self-demote/self-delete). */
  readonly currentUserId = computed(() => this.auth.currentUser()?.id ?? null);

  /** Translated text object that automatically switches when the app language changes. */
  readonly copy = computed(
    () => ADMIN_TRANSLATIONS[this.language.locale()] ?? ADMIN_TRANSLATIONS.en,
  );

  /** Stores the active error key (instead of raw text) so error messages stay translated if language changes. */
  private readonly errorKey = signal<AdminErrorKey | null>(null);

  /** Translated error message shown in the alert banner, or `null` if there is no error. */
  readonly error = computed(() => {
    const key = this.errorKey();
    if (!key) {
      return null;
    }
    return this.copy().errors[key];
  });

  /** Angular lifecycle hook: runs once when the page opens and loads page 0 of users. */
  ngOnInit(): void {
    this.loadUsers();
  }

  /** Angular lifecycle hook: cancels any in-flight HTTP call when the user leaves the Admin page. */
  ngOnDestroy(): void {
    this.currentRequest?.unsubscribe();
  }

  /** Switches between 'users' and 'moderation' tabs and loads page 0 of the chosen tab. */
  switchTab(tab: AdminTab): void {
    if (this.activeTab() === tab) {
      return;
    }
    this.activeTab.set(tab);
    this.errorKey.set(null);
    this.closePanel();
    this.loadCurrentTab(0);
  }

  /** Reloads the currently visible tab at its current page. */
  refresh(): void {
    this.loadCurrentTab(this.page());
  }

  /** Fetches one page of users using the current `search` filter. */
  loadUsers(page = this.page()): void {
    this.startLoad(page, this.api.listUsers(page, PAGE_SIZE, this.search()), 'loadFailed', (res) => {
      this.users.set(res.content);
    });
  }

  /** Fetches one page of moderated content using `moderationType` and `moderationFilter`. */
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

  /** Saves a search query and resets pagination back to page 0. */
  applySearch(query: string): void {
    this.search.set(query);
    this.loadUsers(0);
  }

  /** Clears the search query and reloads page 0 of all users. */
  clearSearch(): void {
    this.search.set('');
    this.loadUsers(0);
  }

  /** Changes the moderated content type (e.g. TRIP -> CHAT_MESSAGE) and loads page 0. */
  setModerationType(type: ModerationType): void {
    this.moderationType.set(type);
    this.loadModeration(0);
  }

  /** Changes the moderation visibility filter (all / visible / hidden) and loads page 0. */
  setModerationFilter(filter: ModerationFilter): void {
    this.moderationFilter.set(filter);
    this.loadModeration(0);
  }

  /** Moves to another page if `nextPage` is within valid bounds. */
  goToPage(nextPage: number): void {
    if (nextPage < 0 || nextPage >= this.totalPages()) {
      return;
    }
    this.loadCurrentTab(nextPage);
  }

  /** Returns `true` if `user` is the currently logged-in admin. */
  isSelf(user: AdminUser): boolean {
    return this.currentUserId() === user.id;
  }

  /** Returns `true` when the user account is active (defaults to `true` if `enabled` is omitted). */
  isEnabled(user: AdminUser): boolean {
    return user.enabled !== false;
  }

  /** Returns `true` when the user has the `'ADMIN'` role. */
  isAdmin(user: AdminUser): boolean {
    return user.roles.includes('ADMIN');
  }

  /** Opens the technical user-details panel for `user`. */
  viewUser(user: AdminUser): void {
    this.selectedUser.set(user);
    this.panelMode.set('details');
  }

  /** Opens the simplified user-profile preview panel for `user`. */
  viewProfile(user: AdminUser): void {
    this.selectedUser.set(user);
    this.panelMode.set('profile');
  }

  /** Closes whichever user panel is currently open. */
  closePanel(): void {
    this.selectedUser.set(null);
    this.panelMode.set(null);
  }

  /** Returns the uppercase first letter of the user's name or email for the fallback avatar. */
  userInitial(user: AdminUser): string {
    const label = user.displayName || user.email || '?';
    return label.charAt(0).toUpperCase();
  }

  /** Returns the formatted total count badge text for the active tab header. */
  headerCountLabel(): string {
    const count = this.totalElements();
    if (this.activeTab() === 'users') {
      return this.copy().usersCount(count);
    }
    return this.copy().moderationCount(count);
  }

  /** Returns the button text for enabling/disabling a user row (or "Updating..." while busy). */
  statusButtonLabel(user: AdminUser): string {
    const actions = this.copy().actions;
    if (this.busyId() === user.id) {
      return actions.updating;
    }
    return this.isEnabled(user) ? actions.disable : actions.enable;
  }

  /** Returns the button text for hiding/restoring a moderated item (or "Updating..." while busy). */
  moderationButtonLabel(item: ModerationItem): string {
    if (this.busyId() === item.id) {
      return this.copy().actions.updating;
    }
    const actions = this.copy().moderation.actions;
    return item.hiddenAt ? actions.restore : actions.hide;
  }

  /** Enables or disables another user's account and updates the local table row on success. */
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
        // Some responses return no body (void), so fall back to copying the user with the new status.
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

  /** Grants or revokes the `'ADMIN'` role for another user. */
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

  /** Asks for confirmation in a modal dialog, then deletes another user and reloads the table. */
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
        // If we just deleted the only user on a later page, step back one page so we don't show an empty page.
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

  /** Hides visible content or restores hidden content, then reloads the moderation list. */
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

  /** Helper that reloads whichever tab is active at the given page number. */
  private loadCurrentTab(page: number): void {
    if (this.activeTab() === 'users') {
      this.loadUsers(page);
    } else {
      this.loadModeration(page);
    }
  }

  /**
   * Shared loader for paginated GET requests (users or moderation).
   * Cancels any previous request, sets loading state, and updates pagination signals.
   */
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

  /** Updates a modified user inside `users()` and inside the open detail panel if it's the same user. */
  private syncUser(updated: AdminUser): void {
    this.users.update((list) => list.map((u) => (u.id === updated.id ? updated : u)));
    if (this.selectedUser()?.id === updated.id) {
      this.selectedUser.set(updated);
    }
  }

  /** Maps HTTP status codes (401, 403, 409) to user-friendly translated error keys. */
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
