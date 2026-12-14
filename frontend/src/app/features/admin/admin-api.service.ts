/**
 * ============================================================================
 * Mini Documentation — admin-api.service.ts
 * ============================================================================
 * Purpose:
 *   Single gateway for all HTTP requests made by the Admin feature.
 *   Uses `ApiClient` for HTTP requests.
 *
 * Confirmed Endpoints (from Admin API Guide):
 *   - GET    /api/v1/admin/users?q=&page=&size=      -> listUsers()
 *   - GET    /api/v1/auth/csrf                       -> primes CSRF cookie
 *   - PATCH  /api/v1/admin/users/:userId/status      -> updateStatus()
 *   - DELETE /api/v1/admin/users/:userId             -> deleteUser()
 *
 * Note on Missing Contract Details:
 *   Role update and content moderation (hide/restore) endpoints are described
 *   in the Admin API Guide as referencing `frontend-api-handoff.md`, which
 *   does not yet list their exact paths/payloads in this repo.
 * ============================================================================
 */

import { inject, Injectable } from '@angular/core';
import { map, Observable, switchMap } from 'rxjs';
import { API_CONFIG } from '@/core/api/api.config';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import { AdminUser, AdminUsersResponse, UserStatusPayload } from './models/admin.model';

/** Base endpoint path for admin user management (`/api/v1/admin/users`). */
const ADMIN_USERS_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.ADMIN}/users`;

/** Endpoint that sets the `XSRF-TOKEN` cookie needed by PATCH/DELETE requests. */
const CSRF_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.CSRF}`;

@Injectable({ providedIn: 'root' })
export class AdminApi {
  private readonly api = inject(ApiClient);

  /**
   * Fetches a paginated list of users, optionally filtered by a search term.
   * Example: `listUsers(0, 20, 'ali')` -> `GET /api/v1/admin/users?page=0&size=20&q=ali`
   */
  listUsers(page = 0, size = 20, search = ''): Observable<PageResponse<AdminUser>> {
    const params: QueryParams = { page, size };
    const trimmed = search.trim();
    if (trimmed) {
      params['q'] = trimmed;
    }

    return this.api
      .get<AdminUsersResponse>(ADMIN_USERS_ENDPOINT, params)
      .pipe(map((response) => this.normalizePage(response, page, size)));
  }

  /**
   * Enables or disables a user account.
   * Primes the CSRF cookie first, then sends `PATCH /api/v1/admin/users/:userId/status`.
   */
  updateStatus(userId: string, enabled: boolean): Observable<AdminUser | void> {
    const url = `${ADMIN_USERS_ENDPOINT}/${encodeURIComponent(userId)}/status`;
    const payload: UserStatusPayload = { enabled };
    return this.withCsrf(() => this.api.patch<AdminUser | void>(url, payload));
  }

  /**
   * Permanently deletes a user account by ID.
   * Primes the CSRF cookie first, then sends `DELETE /api/v1/admin/users/:userId`.
   */
  deleteUser(userId: string): Observable<void> {
    const url = `${ADMIN_USERS_ENDPOINT}/${encodeURIComponent(userId)}`;
    return this.withCsrf(() => this.api.delete<void>(url));
  }

  /**
   * Calls `GET /api/v1/auth/csrf` so the backend sets the `XSRF-TOKEN` cookie,
   * which Angular automatically attaches as `X-XSRF-TOKEN` on PATCH/DELETE.
   */
  private withCsrf<T>(sendRequest: () => Observable<T>): Observable<T> {
    return this.api.get<{ token: string }>(CSRF_ENDPOINT).pipe(switchMap(() => sendRequest()));
  }

  /**
   * Ensures callers always receive a full `PageResponse<AdminUser>`,
   * even if the backend returns a plain array `[...]`.
   */
  private normalizePage(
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
