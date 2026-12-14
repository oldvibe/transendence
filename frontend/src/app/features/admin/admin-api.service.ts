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

const ADMIN_BASE = `${API_CONFIG.BASE_URL}${API_CONFIG.ADMIN}`;
const USERS_ENDPOINT = `${ADMIN_BASE}/users`;
const MODERATION_ENDPOINT = `${ADMIN_BASE}/moderation`;
const CSRF_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.CSRF}`;

@Injectable({ providedIn: 'root' })
export class AdminApi {
  private readonly api = inject(ApiClient);

  listUsers(page = 0, size = 20, search = ''): Observable<PageResponse<AdminUser>> {
    const params: QueryParams = { page, size };
    const trimmed = search.trim();
    if (trimmed) {
      params['q'] = trimmed;
    }

    return this.api
      .get<AdminUsersResponse>(USERS_ENDPOINT, params)
      .pipe(map((res) => (Array.isArray(res) ? this.toPage(res, page, size) : res)));
  }

  getUser(userId: string): Observable<AdminUser> {
    return this.api.get<AdminUser>(`${USERS_ENDPOINT}/${encodeURIComponent(userId)}`);
  }

  updateStatus(userId: string, enabled: boolean): Observable<AdminUser | void> {
    return this.withCsrf(() =>
      this.api.patch<AdminUser | void>(`${USERS_ENDPOINT}/${encodeURIComponent(userId)}/status`, {
        enabled,
      }),
    );
  }

  updateRoles(userId: string, roles: Role[]): Observable<AdminUser> {
    return this.withCsrf(() =>
      this.api.patch<AdminUser>(`${USERS_ENDPOINT}/${encodeURIComponent(userId)}/roles`, {
        roles,
      }),
    );
  }

  deleteUser(userId: string): Observable<void> {
    return this.withCsrf(() =>
      this.api.delete<void>(`${USERS_ENDPOINT}/${encodeURIComponent(userId)}`),
    );
  }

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

  setModerationHidden(
    type: ModerationType,
    contentId: string,
    hidden: boolean,
  ): Observable<void> {
    return this.withCsrf(() =>
      this.api.patch<void>(
        `${MODERATION_ENDPOINT}/${encodeURIComponent(type)}/${encodeURIComponent(contentId)}`,
        { hidden },
      ),
    );
  }

  private withCsrf<T>(sendRequest: () => Observable<T>): Observable<T> {
    return this.api.get<{ token: string }>(CSRF_ENDPOINT).pipe(switchMap(() => sendRequest()));
  }

  private toPage(content: AdminUser[], page: number, size: number): PageResponse<AdminUser> {
    return {
      content,
      page,
      size,
      totalElements: content.length,
      totalPages: content.length > 0 ? 1 : 0,
    };
  }
}
