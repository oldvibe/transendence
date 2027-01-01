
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

export type FriendsTab = 'friends' | 'requests';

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
  private readonly destroyRef = inject(DestroyRef);

  readonly openProfile = output<CommunityUserProfile>();

  readonly activeTab = signal<FriendsTab>('friends');
  readonly friends = signal<FriendResponse[]>([]);
  readonly received = signal<FriendRequestResponse[]>([]);
  readonly sent = signal<FriendRequestResponse[]>([]);
  private readonly pendingReceived = signal<FriendRequestResponse[]>([]);
  private readonly pendingSent = signal<FriendRequestResponse[]>([]);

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

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly statusMessage = signal<string | null>(null);

  private pollTimer?: ReturnType<typeof setInterval>;

  receivedFilter: FriendStatus = 'PENDING';
  sentFilter: FriendStatus = 'PENDING';

  ngOnInit(): void {
    this.loadAll();

    this.pollTimer = setInterval(() => {
      this.refreshInBackground();
    }, 5000);

    this.destroyRef.onDestroy(() => {
      clearInterval(this.pollTimer);
    });
  }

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

  remove(friend: FriendResponse): void {
    this.removeById(friend.id, friend.displayName);
  }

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

  acceptByUserId(userId: string): void {
    const req = this.pendingReceived().find((item) => item.requester.id === userId);
    if (req) {
      this.accept(req);
    }
  }

  rejectByUserId(userId: string): void {
    const req = this.pendingReceived().find((item) => item.requester.id === userId);
    if (req) {
      this.reject(req);
    }
  }

  viewFriend(friend: FriendResponse): void {
    this.openProfile.emit({
      id: friend.id,
      displayName: friend.displayName,
      image: friend.image,
      anonymous: friend.anonymous,
      createdAt: friend.createdAt,
    });
  }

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

  relationFor(userId: string, currentUserId: string | null): ProfileRelation {
    if (currentUserId && userId === currentUserId) {
      return 'SELF';
    }
    return this.relationMap()[userId] ?? 'NONE';
  }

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

  isOnline(userId: string): boolean {
    return this.communityApi.isOnline(userId);
  }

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

  private fetchReceived(): Observable<RequestLists> {
    return this.withPending(this.receivedFilter, (status) =>
      this.friendsApi.getReceivedRequests(status),
    );
  }

  private fetchSent(): Observable<RequestLists> {
    return this.withPending(this.sentFilter, (status) => this.friendsApi.getSentRequests(status));
  }

  private withPending(
    filter: FriendStatus,
    load: (status: FriendStatus) => Observable<FriendRequestResponse[]>,
  ): Observable<RequestLists> {
    return filter === 'PENDING'
      ? load(filter).pipe(map((list) => ({ list, pending: list })))
      : forkJoin({ list: load(filter), pending: load('PENDING') });
  }

  private removePendingReceived(requestId: string): void {
    this.pendingReceived.update((list) => list.filter((item) => item.id !== requestId));
  }

  private startAction(): void {
    this.busy.set(true);
    this.errorMessage.set(null);
    this.statusMessage.set(null);
  }

  private handleActionError(error: unknown): void {
    this.busy.set(false);
    this.errorMessage.set(this.readError(error, 'community.friends.errors.action'));
  }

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
