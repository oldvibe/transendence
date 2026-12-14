/**
 * ============================================================================
 * Mini Documentation — admin.ts (Admin User Management Page)
 * ============================================================================
 * Route:
 *   `/admin` (protected by `authGuard` and `roleGuard` for role `'ADMIN'`)
 *
 * Purpose:
 *   Gives administrators a dashboard to browse paginated users, search by
 *   query, inspect user details/profiles, enable or disable accounts, and
 *   delete users safely.
 *
 * Alignment with Admin API Guide:
 *   - `GET /api/v1/admin/users?q=&page=&size=` for paginated search.
 *   - `PATCH /api/v1/admin/users/:id/status` (`{ enabled }`) to enable/disable.
 *   - `DELETE /api/v1/admin/users/:id` to delete a user.
 *   - Safety rule: prevents an admin from disabling or deleting themselves.
 *   - Access rules: shows clear messages for HTTP 401 (not logged in)
 *     and HTTP 403 (not allowed / missing ADMIN role or CSRF token).
 * ============================================================================
 */

import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { Dialog } from '@angular/cdk/dialog';
import { Subscription } from 'rxjs';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { NotificationService } from '@/core/services/notification.service';
import { Badge } from '@/shared/components/badge/badge';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { AdminApi } from '../../admin-api.service';
import { ADMIN_TRANSLATIONS, AdminErrorKey } from '../../i18n/admin.i18n';
import { AdminPanelMode, AdminUser } from '../../models/admin.model';

/** Default page size shown in the Admin API Guide examples. */
const PAGE_SIZE = 20;

@Component({
  selector: 'app-admin',
  imports: [Badge, TranslocoDirective],
  templateUrl: './admin.html',
  styleUrl: './admin.scss',
})
export class Admin implements OnInit, OnDestroy {
  // --- Injected services ---
  private readonly api = inject(AdminApi);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(Dialog);
  private readonly language = inject(LanguageService);
  private readonly notifications = inject(NotificationService);

  /** Tracks the active fetch request so rapid clicks cancel older requests. */
  private currentRequest?: Subscription;

  // --- Pagination & search signals ---
  /** Current 0-based page index. */
  readonly page = signal(0);
  /** Total number of matching users across all pages. */
  readonly totalElements = signal(0);
  /** Total number of pages available. */
  readonly totalPages = signal(0);
  /** Search query sent to `?search=` on the backend. */
  readonly search = signal('');

  // --- User list & action state signals ---
  /** Users on the current page. */
  readonly users = signal<AdminUser[]>([]);
  /** True while fetching users from the backend. */
  readonly loading = signal(true);
  /** Localized UI copy derived from the active `LanguageService` locale. */
  readonly copy = computed(
    () => ADMIN_TRANSLATIONS[this.language.locale()] ?? ADMIN_TRANSLATIONS.en,
  );

  /** Active error key, or `null` when there is no error. */
  private readonly errorKey = signal<AdminErrorKey | null>(null);
  /** Error banner message, or `null` when there is no error. */
  readonly error = computed(() => {
    const key = this.errorKey();
    return key ? this.copy().errors[key] : null;
  });
  /** ID of the user whose status is currently being toggled. */
  readonly togglingId = signal<string | null>(null);
  /** ID of the user currently being deleted. */
  readonly deletingId = signal<string | null>(null);

  // --- Inspector panel signals ---
  /** User currently open in the bottom inspector panel, or `null` if closed. */
  readonly selectedUser = signal<AdminUser | null>(null);
  /** Controls whether the inspector panel shows `'details'`, `'profile'`, or nothing (`null`). */
  readonly panelMode = signal<AdminPanelMode>(null);

  /** Dummy array used to render 4 loading skeleton rows. */
  readonly skeletons = Array.from({ length: 4 });

  /** ID of the currently signed-in admin, used to prevent self-disable/self-delete. */
  readonly currentUserId = computed(() => this.auth.currentUser()?.id ?? null);

  ngOnInit(): void {
    this.loadUsers();
  }

  ngOnDestroy(): void {
    this.currentRequest?.unsubscribe();
  }

  /**
   * Loads one page of users from `/api/v1/admin/users?q=&page=&size=`.
   */
  loadUsers(page = this.page()): void {
    this.currentRequest?.unsubscribe();
    this.page.set(page);
    this.loading.set(true);
    this.errorKey.set(null);

    this.currentRequest = this.api.listUsers(page, PAGE_SIZE, this.search()).subscribe({
      next: (result) => {
        this.users.set(result.content);
        this.page.set(result.page);
        this.totalElements.set(result.totalElements);
        this.totalPages.set(result.totalPages);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.errorKey.set(this.readErrorKey(err, 'loadFailed'));
        this.loading.set(false);
      },
    });
  }

  /**
   * Submits the search query and resets back to page 0.
   */
  applySearch(query: string): void {
    this.search.set(query);
    this.loadUsers(0);
  }

  /**
   * Clears the active search query and reloads page 0.
   */
  clearSearch(): void {
    this.search.set('');
    this.loadUsers(0);
  }

  /**
   * Navigates to a different page of results (0-based).
   */
  goToPage(nextPage: number): void {
    if (nextPage < 0 || nextPage >= this.totalPages()) {
      return;
    }
    this.loadUsers(nextPage);
  }

  /**
   * Returns true if `user` is the currently signed-in admin.
   * Per Admin API Guide Section 4, an admin cannot disable, demote, or delete themselves.
   */
  isSelf(user: AdminUser): boolean {
    return this.currentUserId() === user.id;
  }

  /**
   * Returns true if the account is enabled (defaults to true when omitted by DTO).
   */
  isEnabled(user: AdminUser): boolean {
    return user.enabled !== false;
  }

  /**
   * Opens the inspector panel showing raw account details for the clicked user.
   */
  viewUser(user: AdminUser): void {
    this.selectedUser.set(user);
    this.panelMode.set('details');
  }

  /**
   * Opens the inspector panel showing the visual profile card for the clicked user.
   */
  viewProfile(user: AdminUser): void {
    this.selectedUser.set(user);
    this.panelMode.set('profile');
  }

  /**
   * Closes the inspector panel.
   */
  closePanel(): void {
    this.selectedUser.set(null);
    this.panelMode.set(null);
  }

  /**
   * Returns a single uppercase initial to show when a user has no avatar image.
   */
  userInitial(user: AdminUser): string {
    const label = user.displayName || user.email || '?';
    return label.charAt(0).toUpperCase();
  }

  /**
   * Enables or disables a user account via `PATCH /api/v1/admin/users/:id/status`.
   * Disabling logs the user out on their next request (backend returns 401).
   */
  toggleStatus(user: AdminUser): void {
    if (this.isSelf(user)) {
      return;
    }

    const nextEnabled = !this.isEnabled(user);
    const label = user.displayName || user.email;

    this.togglingId.set(user.id);
    this.errorKey.set(null);

    this.api.updateStatus(user.id, nextEnabled).subscribe({
      next: (updatedUser) => {
        // Update the user in our local signal list with the new `enabled` status.
        this.users.update((list) =>
          list.map((item) =>
            item.id === user.id ? (updatedUser ?? { ...item, enabled: nextEnabled }) : item,
          ),
        );

        // Keep the open inspector panel in sync if this user is selected.
        if (this.selectedUser()?.id === user.id) {
          this.selectedUser.update((current) =>
            current ? (updatedUser ?? { ...current, enabled: nextEnabled }) : null,
          );
        }

        this.togglingId.set(null);
        const notifications = this.copy().notifications;
        this.notifications.success(
          nextEnabled ? notifications.accountEnabled(label) : notifications.accountDisabled(label),
        );
      },
      error: (err: unknown) => {
        const key = this.readErrorKey(err, 'updateStatusFailed');
        this.togglingId.set(null);
        this.errorKey.set(key);
        this.notifications.error(this.copy().errors[key]);
      },
    });
  }

  /**
   * Prompts the admin for confirmation, then deletes the chosen user via the API.
   */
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

      this.deletingId.set(user.id);
      this.errorKey.set(null);

      this.api.deleteUser(user.id).subscribe({
        next: () => {
          // If we deleted the last user on page > 0, step back one page so the table isn't empty.
          const nextPage =
            this.users().length === 1 && this.page() > 0 ? this.page() - 1 : this.page();

          if (this.selectedUser()?.id === user.id) {
            this.closePanel();
          }

          this.deletingId.set(null);
          this.notifications.success(this.copy().notifications.userDeleted(label));
          this.loadUsers(nextPage);
        },
        error: (err: unknown) => {
          const key = this.readErrorKey(err, 'deleteFailed');
          this.deletingId.set(null);
          this.errorKey.set(key);
          this.notifications.error(this.copy().errors[key]);
        },
      });
    });
  }

  /**
   * Maps HTTP 401 and 403 responses to localized error keys per the Admin API Guide.
   */
  private readErrorKey(err: unknown, fallback: AdminErrorKey): AdminErrorKey {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 401) {
        return 'unauthorized';
      }
      if (err.status === 403) {
        return 'forbidden';
      }
    }
    return fallback;
  }
}
