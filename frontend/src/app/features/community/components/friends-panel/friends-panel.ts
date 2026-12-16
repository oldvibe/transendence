/**
 * Friends Panel component (`<app-friends-panel>`).
 *
 * Displays the signed-in user's friends list and incoming/outgoing friend requests,
 * polls in the background every 5 seconds for new requests, and exposes helper methods
 * so Global Chat and User Profile can send, accept, reject, or remove friendships.
 */

import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, OnInit, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, map, Observable } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CommunityService } from '../../community.service';
import {
  FriendRequestResponse,
  FriendResponse,
  FriendsService,
  FriendStatus,
} from '../../friends.service';
import { CommunityUserProfile, ProfileRelation } from '../user-profile/user-profile';

/** Tabs available inside the Friends Panel. */
export type FriendsTab = 'friends' | 'requests';

/** The requests to display, and the pending ones that decide the buttons on a profile. */
interface RequestLists {
  list: FriendRequestResponse[];
  pending: FriendRequestResponse[];
}

@Component({
  selector: 'app-friends-panel',
  imports: [FormsModule, TranslocoDirective],
  templateUrl: './friends-panel.html',
  styleUrl: './friends-panel.scss',
})
export class FriendsPanel implements OnInit {
  private readonly friendsApi = inject(FriendsService);
  private readonly communityApi = inject(CommunityService);
  private readonly transloco = inject(TranslocoService);
  // `DestroyRef` lets RxJS subscriptions cancel automatically when the component closes.
  private readonly destroyRef = inject(DestroyRef);

  /** Emitted when the user clicks a friend or requester row to view their profile page. */
  readonly openProfile = output<CommunityUserProfile>();

  // --- Panel tabs and lists ---
  /** Active tab ('friends' or 'requests'). */
  readonly activeTab = signal<FriendsTab>('friends');
  /** Accepted friends list. */
  readonly friends = signal<FriendResponse[]>([]);
  /** Incoming friend requests matching `receivedFilter`. */
  readonly received = signal<FriendRequestResponse[]>([]);
  /** Outgoing friend requests matching `sentFilter`. */
  readonly sent = signal<FriendRequestResponse[]>([]);
  /** Pending incoming requests, whatever `receivedFilter` shows. */
  private readonly pendingReceived = signal<FriendRequestResponse[]>([]);
  /** Pending outgoing requests, whatever `sentFilter` shows. */
  private readonly pendingSent = signal<FriendRequestResponse[]>([]);

  /**
   * Lookup map of `{ [userId]: 'FRIEND' | 'RECEIVED' | 'SENT' }` passed to Global Chat
   * so "+ Friend" is hidden for users who are already friends or have a pending request.
   */
  readonly relationMap = computed<Record<string, ProfileRelation>>(() => {
    const map: Record<string, ProfileRelation> = {};
    for (const req of this.pendingSent()) {
      map[req.addressee.id] = 'SENT';
    }
    for (const req of this.pendingReceived()) {
      map[req.requester.id] = 'RECEIVED';
    }
    for (const friend of this.friends()) {
      map[friend.id] = 'FRIEND';
    }
    return map;
  });

  // --- UI loading and feedback signals ---
  /** True while initially loading or manually refreshing the friends list. */
  readonly loading = signal(false);
  /** True while a friend action (send, accept, reject, remove) is running. */
  readonly busy = signal(false);
  /** Translated error text shown in a red alert banner, or `null`. */
  readonly errorMessage = signal<string | null>(null);
  /** Translated confirmation text shown in a green/primary banner, or `null`. */
  readonly statusMessage = signal<string | null>(null);

  /** Handle for the 5-second background polling interval. */
  private pollTimer?: ReturnType<typeof setInterval>;

  /** Status filter selected in the Received Requests dropdown. */
  receivedFilter: FriendStatus = 'PENDING';
  /** Status filter selected in the Sent Requests dropdown. */
  sentFilter: FriendStatus = 'PENDING';

  /** Loads initial data and starts a 5-second polling timer (cleaned up on destroy). */
  ngOnInit(): void {
    this.loadAll();

    this.pollTimer = setInterval(() => {
      this.refreshInBackground();
    }, 5000);

    this.destroyRef.onDestroy(() => {
      clearInterval(this.pollTimer);
    });
  }

  /** Reloads friends, received requests, and sent requests together (shows loading indicator). */
  loadAll(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.friendsApi
      .getFriends()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => {
          this.friends.set(list);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(this.readError(err, 'community.friends.errors.load'));
        },
      });

    this.loadReceived();
    this.loadSent();
  }

  /** Fetches received friend requests using `receivedFilter`. */
  loadReceived(): void {
    this.fetchReceived()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ list, pending }) => {
          this.received.set(list);
          this.pendingReceived.set(pending);
        },
        error: (err) =>
          this.errorMessage.set(this.readError(err, 'community.friends.errors.requests')),
      });
  }

  /** Fetches sent friend requests using `sentFilter`. */
  loadSent(): void {
    this.fetchSent()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ list, pending }) => {
          this.sent.set(list);
          this.pendingSent.set(pending);
        },
        error: (err) =>
          this.errorMessage.set(this.readError(err, 'community.friends.errors.requests')),
      });
  }

  /**
   * Sends a friend request to `userId` (triggered from Global Chat or User Profile).
   * Updates `sent` right away and reloads the sent requests list.
   */
  sendRequest(userId: string): void {
    const cleanId = userId.trim();
    if (!cleanId || this.busy()) {
      return;
    }

    this.startAction();

    this.friendsApi
      .sendRequest(cleanId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (request) => {
          this.busy.set(false);
          this.pendingSent.update((list) => [request, ...list.filter((item) => item.id !== request.id)]);
          if (this.sentFilter === 'PENDING') {
            this.sent.update((list) => [request, ...list.filter((item) => item.id !== request.id)]);
          }
          this.statusMessage.set(
            this.transloco.translate('community.friends.requestSent', {
              name: request.addressee.displayName,
            }),
          );
          this.loadSent();
        },
        error: (err) => {
          this.handleActionError(err);
          if (err instanceof HttpErrorResponse && err.status === 409) {
            this.refreshInBackground();
          }
        },
      });
  }

  /** Accepts an incoming friend request, moves the user into `friends`, and shows a status message. */
  accept(request: FriendRequestResponse): void {
    if (this.busy()) {
      return;
    }

    this.startAction();

    this.friendsApi
      .acceptRequest(request.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (friend) => {
          this.busy.set(false);
          this.received.update((list) => list.filter((item) => item.id !== request.id));
          this.removePendingReceived(request.id);
          this.friends.update((list) => [friend, ...list.filter((item) => item.id !== friend.id)]);
          this.statusMessage.set(
            this.transloco.translate('community.friends.accepted', { name: friend.displayName }),
          );
        },
        error: (err) => this.handleActionError(err),
      });
  }

  /** Rejects an incoming friend request and updates or removes it from the received list. */
  reject(request: FriendRequestResponse): void {
    if (this.busy()) {
      return;
    }

    this.startAction();

    this.friendsApi
      .rejectRequest(request.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.busy.set(false);
          this.removePendingReceived(request.id);
          if (this.receivedFilter === 'PENDING') {
            this.received.update((list) => list.filter((item) => item.id !== request.id));
          } else {
            this.received.update((list) =>
              list.map((item) => (item.id === request.id ? updated : item)),
            );
          }
          this.statusMessage.set(this.transloco.translate('community.friends.rejected'));
        },
        error: (err) => this.handleActionError(err),
      });
  }

  /** Removes a friend row from the Friends tab. */
  remove(friend: FriendResponse): void {
    this.removeById(friend.id, friend.displayName);
  }

  /** Removes a friend by user ID (used both from the Friends tab and from `UserProfile`). */
  removeById(userId: string, displayName: string): void {
    if (this.busy()) {
      return;
    }

    this.startAction();

    this.friendsApi
      .removeFriend(userId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.friends.update((list) => list.filter((item) => item.id !== userId));
          this.statusMessage.set(
            this.transloco.translate('community.friends.removed', { name: displayName }),
          );
        },
        error: (err) => this.handleActionError(err),
      });
  }

  /** Finds a pending request from `userId` and accepts it (called from `UserProfile`). */
  acceptByUserId(userId: string): void {
    const req = this.pendingReceived().find((item) => item.requester.id === userId);
    if (req) {
      this.accept(req);
    }
  }

  /** Finds a pending request from `userId` and rejects it (called from `UserProfile`). */
  rejectByUserId(userId: string): void {
    const req = this.pendingReceived().find((item) => item.requester.id === userId);
    if (req) {
      this.reject(req);
    }
  }

  /** Emits `openProfile` for an existing friend (includes `createdAt`). */
  viewFriend(friend: FriendResponse): void {
    this.openProfile.emit({
      id: friend.id,
      displayName: friend.displayName,
      image: friend.image,
      anonymous: friend.anonymous,
      createdAt: friend.createdAt,
    });
  }

  /** Emits `openProfile` for a user summary from a received or sent request. */
  viewSummary(user: {
    id: string;
    displayName: string;
    image: string | null;
    anonymous: boolean;
  }): void {
    this.openProfile.emit({
      id: user.id,
      displayName: user.displayName,
      image: user.image,
      anonymous: user.anonymous,
    });
  }

  /**
   * Builds a `CommunityUserProfile` object for someone clicked in Global Chat.
   * Reuses known avatar/info if they are already in `friends`, `received`, or `sent`.
   */
  buildProfile(id: string, displayName: string): CommunityUserProfile {
    const existingFriend = this.friends().find((item) => item.id === id);
    if (existingFriend) {
      return {
        id: existingFriend.id,
        displayName: existingFriend.displayName,
        image: existingFriend.image,
        anonymous: existingFriend.anonymous,
        createdAt: existingFriend.createdAt,
      };
    }

    const fromReceived = this.received().find((item) => item.requester.id === id);
    if (fromReceived) {
      return fromReceived.requester;
    }

    const fromSent = this.sent().find((item) => item.addressee.id === id);
    if (fromSent) {
      return fromSent.addressee;
    }

    return { id, displayName, image: null, anonymous: false };
  }

  /** Determines the current relationship between the signed-in user and `userId`. */
  relationFor(userId: string, currentUserId: string | null): ProfileRelation {
    if (currentUserId && userId === currentUserId) {
      return 'SELF';
    }
    return this.relationMap()[userId] ?? 'NONE';
  }

  /** Builds a `{ [userId]: imageUrl }` lookup map so Global Chat can display friends' avatars. */
  avatarMap(): Record<string, string | null> {
    const map: Record<string, string | null> = {};
    for (const friend of this.friends()) {
      map[friend.id] = friend.image;
    }
    return map;
  }

  /** Returns the uppercase first letter of `name` for fallback avatar circles. */
  initial(name: string): string {
    const clean = name.trim();
    return clean ? clean[0].toUpperCase() : '?';
  }

  /** Returns `true` if `userId` is currently online in global presence. */
  isOnline(userId: string): boolean {
    return this.communityApi.isOnline(userId);
  }

  /** Silently refreshes friends and requests in the background without showing a spinner or error banner. */
  private refreshInBackground(): void {
    this.friendsApi
      .getFriends()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => this.friends.set(list),
        error: () => {},
      });

    this.fetchReceived()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ list, pending }) => {
          this.received.set(list);
          this.pendingReceived.set(pending);
        },
        error: () => {},
      });

    this.fetchSent()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ list, pending }) => {
          this.sent.set(list);
          this.pendingSent.set(pending);
        },
        error: () => {},
      });
  }

  /** Fetches the received requests for `receivedFilter`, along with the pending ones. */
  private fetchReceived(): Observable<RequestLists> {
    return this.withPending(this.receivedFilter, (status) =>
      this.friendsApi.getReceivedRequests(status),
    );
  }

  /** Fetches the sent requests for `sentFilter`, along with the pending ones. */
  private fetchSent(): Observable<RequestLists> {
    return this.withPending(this.sentFilter, (status) => this.friendsApi.getSentRequests(status));
  }

  /** Loads the filtered list, and the pending requests too when the filter leaves them out. */
  private withPending(
    filter: FriendStatus,
    load: (status: FriendStatus) => Observable<FriendRequestResponse[]>,
  ): Observable<RequestLists> {
    return filter === 'PENDING'
      ? load(filter).pipe(map((list) => ({ list, pending: list })))
      : forkJoin({ list: load(filter), pending: load('PENDING') });
  }

  /** Forgets an incoming request once it is accepted or rejected. */
  private removePendingReceived(requestId: string): void {
    this.pendingReceived.update((list) => list.filter((item) => item.id !== requestId));
  }

  /** Marks the panel busy and clears previous feedback messages before an action starts. */
  private startAction(): void {
    this.busy.set(true);
    this.errorMessage.set(null);
    this.statusMessage.set(null);
  }

  /** Clears busy state and shows a translated error message when a friend action fails. */
  private handleActionError(error: unknown): void {
    this.busy.set(false);
    this.errorMessage.set(this.readError(error, 'community.friends.errors.action'));
  }

  /** Returns a translated message for a failed call; the API's own text is technical and English-only. */
  private readError(error: unknown, fallbackKey: string): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 400) {
        return this.transloco.translate('community.friends.errors.invalid');
      }
      if (error.status === 404) {
        return this.transloco.translate('community.friends.errors.notFound');
      }
      if (error.status === 409) {
        return this.transloco.translate('community.friends.errors.conflict');
      }
    }
    return this.transloco.translate(fallbackKey);
  }
}
