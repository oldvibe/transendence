import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, OnInit, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { CommunityService } from '../../community.service';
import {
  FriendRequestResponse,
  FriendResponse,
  FriendsService,
  FriendStatus,
} from '../../friends.service';
import { CommunityUserProfile, ProfileRelation } from '../user-profile/user-profile';

export type FriendsTab = 'friends' | 'requests' | 'add';

@Component({
  selector: 'app-friends-panel',
  imports: [FormsModule],
  templateUrl: './friends-panel.html',
  styleUrl: './friends-panel.scss',
})
export class FriendsPanel implements OnInit {
  private readonly friendsApi = inject(FriendsService);
  private readonly communityApi = inject(CommunityService);
  private readonly destroyRef = inject(DestroyRef);

  readonly openProfile = output<CommunityUserProfile>();

  readonly activeTab = signal<FriendsTab>('friends');
  readonly friends = signal<FriendResponse[]>([]);
  readonly received = signal<FriendRequestResponse[]>([]);
  readonly sent = signal<FriendRequestResponse[]>([]);

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly statusMessage = signal<string | null>(null);

  private pollTimer?: ReturnType<typeof setInterval>;

  targetUserId = '';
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

  private refreshInBackground(): void {
    this.friendsApi
      .getFriends()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => this.friends.set(list),
        error: () => {},
      });

    this.friendsApi
      .getReceivedRequests(this.receivedFilter)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => this.received.set(list),
        error: () => {},
      });

    this.friendsApi
      .getSentRequests(this.sentFilter)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => this.sent.set(list),
        error: () => {},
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
          this.errorMessage.set(this.readError(err, 'Could not load friends.'));
        },
      });

    this.loadReceived();
    this.loadSent();
  }

  loadReceived(): void {
    this.friendsApi
      .getReceivedRequests(this.receivedFilter)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => this.received.set(list),
        error: (err) =>
          this.errorMessage.set(this.readError(err, 'Could not load received requests.')),
      });
  }

  loadSent(): void {
    this.friendsApi
      .getSentRequests(this.sentFilter)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (list) => this.sent.set(list),
        error: (err) =>
          this.errorMessage.set(this.readError(err, 'Could not load sent requests.')),
      });
  }

  sendRequest(userId = this.targetUserId): void {
    const cleanId = userId.trim();
    if (!cleanId || this.busy()) {
      return;
    }

    this.busy.set(true);
    this.errorMessage.set(null);
    this.statusMessage.set(null);

    this.friendsApi
      .sendRequest(cleanId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (request) => {
          this.busy.set(false);
          if (userId === this.targetUserId) {
            this.targetUserId = '';
          }
          this.statusMessage.set(`Friend request sent to ${request.addressee.displayName}.`);
          this.loadSent();
        },
        error: (err) => {
          this.busy.set(false);
          this.errorMessage.set(this.readError(err, 'Could not send friend request.'));
        },
      });
  }

  accept(request: FriendRequestResponse): void {
    if (this.busy()) {
      return;
    }

    this.busy.set(true);
    this.errorMessage.set(null);
    this.statusMessage.set(null);

    this.friendsApi
      .acceptRequest(request.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (friend) => {
          this.busy.set(false);
          this.received.update((list) => list.filter((item) => item.id !== request.id));
          this.friends.update((list) => [friend, ...list.filter((item) => item.id !== friend.id)]);
          this.statusMessage.set(`You and ${friend.displayName} are now friends.`);
        },
        error: (err) => {
          this.busy.set(false);
          this.errorMessage.set(this.readError(err, 'Could not accept friend request.'));
        },
      });
  }

  reject(request: FriendRequestResponse): void {
    if (this.busy()) {
      return;
    }

    this.busy.set(true);
    this.errorMessage.set(null);
    this.statusMessage.set(null);

    this.friendsApi
      .rejectRequest(request.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.busy.set(false);
          if (this.receivedFilter === 'PENDING') {
            this.received.update((list) => list.filter((item) => item.id !== request.id));
          } else {
            this.received.update((list) =>
              list.map((item) => (item.id === request.id ? updated : item)),
            );
          }
          this.statusMessage.set('Friend request rejected.');
        },
        error: (err) => {
          this.busy.set(false);
          this.errorMessage.set(this.readError(err, 'Could not reject friend request.'));
        },
      });
  }

  remove(friend: FriendResponse): void {
    this.removeById(friend.id, friend.displayName);
  }

  removeById(userId: string, displayName?: string): void {
    if (this.busy()) {
      return;
    }

    this.busy.set(true);
    this.errorMessage.set(null);
    this.statusMessage.set(null);

    this.friendsApi
      .removeFriend(userId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.friends.update((list) => list.filter((item) => item.id !== userId));
          this.statusMessage.set(
            displayName ? `Removed ${displayName} from friends.` : 'Friend removed.',
          );
        },
        error: (err) => {
          this.busy.set(false);
          this.errorMessage.set(this.readError(err, 'Could not remove friend.'));
        },
      });
  }

  acceptByUserId(userId: string): void {
    const req = this.received().find(
      (item) => item.requester.id === userId && item.status === 'PENDING',
    );
    if (req) {
      this.accept(req);
    }
  }

  rejectByUserId(userId: string): void {
    const req = this.received().find(
      (item) => item.requester.id === userId && item.status === 'PENDING',
    );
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

  viewSummary(user: { id: string; displayName: string; image: string | null; anonymous: boolean }): void {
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
    if (this.friends().some((item) => item.id === userId)) {
      return 'FRIEND';
    }
    if (this.received().some((item) => item.requester.id === userId && item.status === 'PENDING')) {
      return 'RECEIVED';
    }
    if (this.sent().some((item) => item.addressee.id === userId && item.status === 'PENDING')) {
      return 'SENT';
    }
    return 'NONE';
  }

  avatarMap(): Record<string, string | null> {
    const map: Record<string, string | null> = {};
    for (const friend of this.friends()) {
      map[friend.id] = friend.image;
    }
    return map;
  }

  initial(name: string): string {
    const clean = name.trim();
    return clean ? clean[0].toUpperCase() : '?';
  }

  isOnline(userId: string): boolean {
    return this.communityApi.isOnline(userId);
  }

  private readError(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse && error.error && typeof error.error === 'object') {
      const message = (error.error as { message?: unknown }).message;
      if (typeof message === 'string' && message.trim()) {
        return message;
      }
    }
    return fallback;
  }
}
