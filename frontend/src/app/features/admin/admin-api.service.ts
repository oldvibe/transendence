/**
 * ============================================================================
 * Mini Documentation — admin-api.service.ts
 * ============================================================================
 * Purpose:
 *   Single gateway for all HTTP requests made by the Admin feature.
 *   Uses `ApiClient` for HTTP requests.
 *
 * Confirmed Endpoints (from Admin API Guide):
 *   - GET    /api/v1/admin/users?page=&size=&search=  -> listUsers()
 *   - PATCH  /api/v1/admin/users/:userId/status       -> updateStatus()
 *   - DELETE /api/v1/admin/users/:userId              -> deleteUser()
 *
 * Note on Missing Contract Details:
 *   Role update and content moderation (hide/restore) endpoints are described
 *   in the Admin API Guide as referencing `frontend-api-handoff.md`, which
 *   does not yet list their exact paths/payloads in this repo.
 * ============================================================================
 */

import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { API_CONFIG } from '@/core/api/api.config';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import { AdminUser, AdminUsersResponse, UserStatusPayload } from './models/admin.model';

/** Base endpoint path for admin user management (`/api/v1/admin/users`). */
const ADMIN_USERS_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.ADMIN}/users`;

@Injectable({ providedIn: 'root' })
export class AdminApi {
  private readonly api = inject(ApiClient);

  /**
   * Fetches a paginated list of users, optionally filtered by a search term.
   * Example: `listUsers(0, 20, 'ali')` -> `GET /api/v1/admin/users?page=0&size=20&search=ali`
   */
  listUsers(page = 0, size = 20, search = ''): Observable<PageResponse<AdminUser>> {
    const params: QueryParams = { page, size };
    const trimmed = search.trim();
    if (trimmed) {
      params['search'] = trimmed;
    }

    return this.api
      .get<AdminUsersResponse>(ADMIN_USERS_ENDPOINT, params)
      .pipe(map((response) => this.normalizePage(response, page, size)));
  }

  /**
   * Enables or disables a user account.
   * Sends `PATCH /api/v1/admin/users/:userId/status` with `{ enabled }`.
   */
  updateStatus(userId: string, enabled: boolean): Observable<AdminUser | void> {
    const url = `${ADMIN_USERS_ENDPOINT}/${encodeURIComponent(userId)}/status`;
    const payload: UserStatusPayload = { enabled };
    return this.api.patch<AdminUser | void>(url, payload);
  }

  /**
   * Permanently deletes a user account by ID.
   * Sends `DELETE /api/v1/admin/users/:userId`.
   */
  deleteUser(userId: string): Observable<void> {
    const url = `${ADMIN_USERS_ENDPOINT}/${encodeURIComponent(userId)}`;
    return this.api.delete<void>(url);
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
