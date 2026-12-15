import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, switchMap } from 'rxjs';
import { CSRF_HEADER_NAME } from '@/core/auth/auth.models';
import { CsrfService } from '@/core/auth/csrf.service';

export type FriendStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export interface FriendUserSummary {
  id: string;
  displayName: string;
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

  sendRequest(userId: string): Observable<FriendRequestResponse> {
    const cleanId = encodeURIComponent(userId.trim());
    return this.csrf.getCsrfToken().pipe(
      switchMap((token) =>
        this.http.post<FriendRequestResponse>(`${this.base}/requests/${cleanId}`, null, {
          headers: this.csrfHeaders(token),
        }),
      ),
    );
  }

  acceptRequest(requestId: string): Observable<FriendResponse> {
    const cleanId = encodeURIComponent(requestId);
    return this.csrf.getCsrfToken().pipe(
      switchMap((token) =>
        this.http.post<FriendResponse>(`${this.base}/requests/${cleanId}/accept`, null, {
          headers: this.csrfHeaders(token),
        }),
      ),
    );
  }

  rejectRequest(requestId: string): Observable<FriendRequestResponse> {
    const cleanId = encodeURIComponent(requestId);
    return this.csrf.getCsrfToken().pipe(
      switchMap((token) =>
        this.http.post<FriendRequestResponse>(`${this.base}/requests/${cleanId}/reject`, null, {
          headers: this.csrfHeaders(token),
        }),
      ),
    );
  }

  removeFriend(userId: string): Observable<void> {
    const cleanId = encodeURIComponent(userId);
    return this.csrf.getCsrfToken().pipe(
      switchMap((token) =>
        this.http.delete<void>(`${this.base}/${cleanId}`, {
          headers: this.csrfHeaders(token),
        }),
      ),
    );
  }

  private csrfHeaders(token: string): HttpHeaders {
    return new HttpHeaders({ [CSRF_HEADER_NAME]: token });
  }
}
