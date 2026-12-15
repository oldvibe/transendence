/**
 * HTTP service for all Admin backend API calls (managing users and moderating content).
 *
 * Notice how modifying requests (PATCH / DELETE) call `withCsrf(...)` first:
 * the backend requires a fresh CSRF token before allowing state-changing requests.
 */

import { inject, Injectable } from '@angular/core';
import { map, Observable, switchMap } from 'rxjs';
import { API_CONFIG } from '@/core/api/api.config';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import {
  AdminUser,
  AdminUsersResponse,
  ModerationItem,
  ModerationType,
  Role,
} from './models/admin.model';

// Base URLs built from the shared API configuration so endpoints stay consistent.
const ADMIN_BASE = `${API_CONFIG.BASE_URL}${API_CONFIG.ADMIN}`;
const USERS_ENDPOINT = `${ADMIN_BASE}/users`;
const MODERATION_ENDPOINT = `${ADMIN_BASE}/moderation`;
const CSRF_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.CSRF}`;

@Injectable({ providedIn: 'root' })
export class AdminApi {
  // `inject(ApiClient)` grabs Angular's shared HTTP wrapper for our app.
  private readonly api = inject(ApiClient);

  /**
   * Fetches one page of users, optionally filtered by a search string.
   * If the backend returns a plain array instead of a page object, `toPage` wraps it
   * so the component always receives the same `PageResponse` shape.
   */
  listUsers(page = 0, size = 20, search = ''): Observable<PageResponse<AdminUser>> {
    const params: QueryParams = { page, size };
    const trimmed = search.trim();
    if (trimmed) {
      params['q'] = trimmed;
    }

    return this.api
      .get<AdminUsersResponse>(USERS_ENDPOINT, params)
      .pipe(map((response) => this.normalizeUsersPage(response, page, size)));
  }

  /** Fetches full details for a single user by ID. */
  getUser(userId: string): Observable<AdminUser> {
    const safeId = encodeURIComponent(userId);
    return this.api.get<AdminUser>(`${USERS_ENDPOINT}/${safeId}`);
  }

  /** Enables or disables a user account (`enabled = false` blocks them from signing in). */
  updateStatus(userId: string, enabled: boolean): Observable<AdminUser | void> {
    const safeId = encodeURIComponent(userId);
    return this.withCsrf(() =>
      this.api.patch<AdminUser | void>(`${USERS_ENDPOINT}/${safeId}/status`, { enabled }),
    );
  }

  /** Replaces a user's list of roles (for example `['USER']` or `['USER', 'ADMIN']`). */
  updateRoles(userId: string, roles: Role[]): Observable<AdminUser> {
    const safeId = encodeURIComponent(userId);
    return this.withCsrf(() =>
      this.api.patch<AdminUser>(`${USERS_ENDPOINT}/${safeId}/roles`, { roles }),
    );
  }

  /** Permanently deletes a user account from the database. */
  deleteUser(userId: string): Observable<void> {
    const safeId = encodeURIComponent(userId);
    return this.withCsrf(() => this.api.delete<void>(`${USERS_ENDPOINT}/${safeId}`));
  }

  /**
   * Fetches one page of moderated content (trips, chat messages, discussions, or replies).
   * Pass `hidden` to filter by hidden-only (`true`) or visible-only (`false`).
   */
  listModeration(
    type: ModerationType,
    page = 0,
    size = 20,
    hidden?: boolean,
  ): Observable<PageResponse<ModerationItem>> {
    const params: QueryParams = { type, page, size };
    if (hidden !== undefined) {
      params['hidden'] = hidden;
    }
    return this.api.get<PageResponse<ModerationItem>>(MODERATION_ENDPOINT, params);
  }

  /** Hides (`hidden = true`) or restores (`hidden = false`) a moderated content item. */
  setModerationHidden(
    type: ModerationType,
    contentId: string,
    hidden: boolean,
  ): Observable<void> {
    const safeType = encodeURIComponent(type);
    const safeContentId = encodeURIComponent(contentId);
    return this.withCsrf(() =>
      this.api.patch<void>(`${MODERATION_ENDPOINT}/${safeType}/${safeContentId}`, { hidden }),
    );
  }

  /**
   * Fetches a CSRF token first, then runs `sendRequest()`.
   * `switchMap` waits for the GET CSRF call to finish and switches to the actual request.
   */
  private withCsrf<T>(sendRequest: () => Observable<T>): Observable<T> {
    return this.api.get<{ token: string }>(CSRF_ENDPOINT).pipe(switchMap(() => sendRequest()));
  }

  /** Converts either an array or a `PageResponse` into a consistent `PageResponse`. */
  private normalizeUsersPage(
    response: AdminUsersResponse,
    page: number,
    size: number,
  ): PageResponse<AdminUser> {
    if (!Array.isArray(response)) {
      return response;
    }

    return {
      content: response,
      page,
      size,
      totalElements: response.length,
      totalPages: response.length > 0 ? 1 : 0,
    };
  }
}
