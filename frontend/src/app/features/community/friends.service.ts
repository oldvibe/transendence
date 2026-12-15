/**
 * HTTP service for managing friendships and friend requests (`/api/v1/friends`).
 *
 * State-changing calls (POST / DELETE) rely on `crsfHeaderInterceptor` to attach
 * the `X-XSRF-TOKEN` header automatically for `/api/v1/*` endpoints.
 */

import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_CONFIG } from '@/core/api/api.config';

/** Possible states of a friend request. */
export type FriendStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

/** Minimal public info about a user inside a friend request. */
export interface FriendUserSummary {
  /** Unique user ID. */
  id: string;
  /** Display name shown in the UI. */
  displayName: string;
  /** Avatar image URL, or `null` when using a fallback initial badge. */
  image: string | null;
  /** True if the user is a guest/anonymous account. */
  anonymous: boolean;
}

/** An accepted friend entry returned by `GET /api/v1/friends`. */
export interface FriendResponse {
  /** Friend's user ID. */
  id: string;
  /** Friend's display name. */
  displayName: string;
  /** Friend's avatar URL, or `null`. */
  image: string | null;
  /** True if the friend is an anonymous account. */
  anonymous: boolean;
  /** ISO timestamp when the friendship was created/accepted. */
  createdAt: string;
}

/** A friend request record (either sent or received). */
export interface FriendRequestResponse {
  /** Unique friend request ID. */
  id: string;
  /** User who sent the request. */
  requester: FriendUserSummary;
  /** User who received the request. */
  addressee: FriendUserSummary;
  /** Current status (`PENDING`, `ACCEPTED`, or `REJECTED`). */
  status: FriendStatus;
  /** ISO timestamp when the request was sent. */
  createdAt: string;
  /** ISO timestamp when the request was last updated. */
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class FriendsService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API_CONFIG.BASE_URL}${API_CONFIG.FRIENDS}`;

  /** Lists all accepted friends of the signed-in user. */
  getFriends(): Observable<FriendResponse[]> {
    return this.http.get<FriendResponse[]>(this.base);
  }

  /** Lists friend requests sent TO the signed-in user, optionally filtered by status. */
  getReceivedRequests(status?: FriendStatus): Observable<FriendRequestResponse[]> {
    if (status) {
      return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/received`, {
        params: { status },
      });
    }
    return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/received`);
  }

  /** Lists friend requests sent BY the signed-in user, optionally filtered by status. */
  getSentRequests(status?: FriendStatus): Observable<FriendRequestResponse[]> {
    if (status) {
      return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/sent`, {
        params: { status },
      });
    }
    return this.http.get<FriendRequestResponse[]>(`${this.base}/requests/sent`);
  }

  /** Sends a friend request to `userId`. */
  sendRequest(userId: string): Observable<FriendRequestResponse> {
    const cleanId = encodeURIComponent(userId.trim());
    return this.http.post<FriendRequestResponse>(`${this.base}/requests/${cleanId}`, null);
  }

  /** Accepts an incoming friend request by its request ID and returns the new `FriendResponse`. */
  acceptRequest(requestId: string): Observable<FriendResponse> {
    const cleanId = encodeURIComponent(requestId);
    return this.http.post<FriendResponse>(`${this.base}/requests/${cleanId}/accept`, null);
  }

  /** Rejects an incoming friend request by its request ID. */
  rejectRequest(requestId: string): Observable<FriendRequestResponse> {
    const cleanId = encodeURIComponent(requestId);
    return this.http.post<FriendRequestResponse>(`${this.base}/requests/${cleanId}/reject`, null);
  }

  /** Removes an existing friend by their user ID. */
  removeFriend(userId: string): Observable<void> {
    const cleanId = encodeURIComponent(userId);
    return this.http.delete<void>(`${this.base}/${cleanId}`);
  }
}
