/**
 * HTTP service for managing friendships and friend requests (`/api/friends`).
 *
 * State-changing calls (POST / DELETE) first fetch a CSRF token from `CsrfService`
 * and attach it in the `X-XSRF-TOKEN` header (`CSRF_HEADER_NAME`).
 */

import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, switchMap } from 'rxjs';
import { CSRF_HEADER_NAME } from '@/core/auth/auth.models';
import { CsrfService } from '@/core/auth/csrf.service';

export type FriendStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export interface FriendUserSummary {
  id: string;
  displayName: string;
  /** Avatar image URL, or `null` when using a fallback initial badge. */
  image: string | null;
  anonymous: boolean;
}

export interface FriendResponse {
  id: string;
  displayName: string;
  image: string | null;
  anonymous: boolean;
  createdAt: string;
}

export interface FriendRequestResponse {
  id: string;
  requester: FriendUserSummary;
  addressee: FriendUserSummary;
  status: FriendStatus;
  createdAt: string;
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class FriendsService {
  private readonly http = inject(HttpClient);
  private readonly csrf = inject(CsrfService);
  private readonly base = '/api/friends';

  getFriends(): Observable<FriendResponse[]> {
    return this.http.get<FriendResponse[]>(this.base);
  }

  getReceivedRequests(status?: FriendStatus): Observable<FriendRequestResponse[]> {
    if (status) {
      return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/received`, {
        params: { status },
      });
    }
    return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/received`);
  }

  getSentRequests(status?: FriendStatus): Observable<FriendRequestResponse[]> {
    if (status) {
      return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/sent`, {
        params: { status },
      });
    }
    return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/sent`);
  }

  /** Sends a friend request to `userId` (after fetching a CSRF token). */
  sendRequest(userId: string): Observable<FriendRequestResponse> {
    const cleanId = encodeURIComponent(userId.trim());
    return this.withCsrf((headers) =>
      this.http.post<FriendRequestResponse>(`${this.base}/requests/${cleanId}`, null, { headers }),
    );
  }

  acceptRequest(requestId: string): Observable<FriendResponse> {
    const cleanId = encodeURIComponent(requestId);
    return this.withCsrf((headers) =>
      this.http.post<FriendResponse>(`${this.base}/requests/${cleanId}/accept`, null, { headers }),
    );
  }

  rejectRequest(requestId: string): Observable<FriendRequestResponse> {
    const cleanId = encodeURIComponent(requestId);
    return this.withCsrf((headers) =>
      this.http.post<FriendRequestResponse>(`${this.base}/requests/${cleanId}/reject`, null, {
        headers,
      }),
    );
  }

  removeFriend(userId: string): Observable<void> {
    const cleanId = encodeURIComponent(userId);
    return this.withCsrf((headers) =>
      this.http.delete<void>(`${this.base}/${cleanId}`, { headers }),
    );
  }

  /** Fetches the CSRF token, builds the header, and executes the provided HTTP call. */
  private withCsrf<T>(sendRequest: (headers: HttpHeaders) => Observable<T>): Observable<T> {
    return this.csrf
      .getCsrfToken()
      .pipe(switchMap((token) => sendRequest(new HttpHeaders({ [CSRF_HEADER_NAME]: token }))));
  }
}
