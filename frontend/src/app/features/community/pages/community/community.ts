import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { City } from '@/features/cities/city.model';
import { PageResponse } from '@/shared/models/page-response';
import {
  Channel,
  CommunityService,
  Discussion,
  DiscussionDetail,
} from '../../community.service';
import { FriendsPanel } from '../../components/friends-panel/friends-panel';
import { ChatUserSelection, GlobalChat } from '../../components/global-chat/global-chat';
import {
  CommunityUserProfile,
  UserProfile,
} from '../../components/user-profile/user-profile';

@Component({
  selector: 'app-community',
  templateUrl: './community.html',
  styleUrl: './community.scss',
  imports: [FormsModule, TranslocoDirective, GlobalChat, FriendsPanel, UserProfile],
})
export class Community implements OnInit {
  private readonly api = inject(CommunityService);
  private readonly auth = inject(AuthService);
  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);

  private activeDiscussionId: string | null = null;

  readonly channels = signal<Channel[]>([]);
  readonly cities = signal<City[]>([]);
  readonly selected = signal<Channel | null>(null);
  readonly discussions = signal<Discussion[]>([]);
  readonly detail = signal<DiscussionDetail | null>(null);
  readonly selectedProfile = signal<CommunityUserProfile | null>(null);

  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal(false);
  readonly discussionsLoading = signal(false);
  readonly threadLoading = signal(false);

  readonly channelPage = signal(0);
  readonly channelPages = signal(0);
  readonly discussionPage = signal(0);
  readonly discussionPages = signal(0);

  /** The last channel name was refused because another channel already has it. */
  readonly channelNameTaken = signal(false);

  channelName = '';
  channelDescription = '';
  cityId = '';
  discussionTitle = '';
  discussionBody = '';
  replyBody = '';

  ngOnInit(): void {
    this.loadChannels();
    this.loadCities();
  }

  currentUserId(): string | null {
    return this.auth.currentUser()?.id ?? null;
  }

  isOnline(userId: string): boolean {
    return this.api.isOnline(userId);
  }

  openChatProfile(user: ChatUserSelection, friendsPanel: FriendsPanel): void {
    const me = this.auth.currentUser();
    if (me && me.id === user.id) {
      this.selectedProfile.set({
        id: me.id,
        displayName: me.displayName,
        image: me.image,
        anonymous: me.anonymous,
      });
      return;
    }
    this.selectedProfile.set(friendsPanel.buildProfile(user.id, user.displayName));
  }

  retry(): void {
    this.loadChannels(this.channelPage());
    if (!this.cities().length) {
      this.loadCities();
    }
  }

  loadCities(): void {
    this.http
      .get<PageResponse<City>>('/api/v1/cities', { params: { size: 100 } })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (page) => this.cities.set(page.content),
        error: () => {
          // City selection is optional when creating a channel.
        },
      });
  }

  loadChannels(page = this.channelPage()): void {
    if (page < 0) {
      return;
    }

    this.error.set(false);
    this.loading.set(true);

    this.api
      .channels(page)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.channels.set(result.content);
          this.channelPage.set(result.page);
          this.channelPages.set(result.totalPages);
          this.loading.set(false);

          const current = this.selected();
          if (current) {
            const updated = result.content.find((item) => item.id === current.id);
            if (updated) {
              this.selected.set(updated);
            }
          }
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }

  createChannel(): void {
    if (this.busy() || !this.channelName.trim()) {
      return;
    }

    this.busy.set(true);
    this.error.set(false);
    this.channelNameTaken.set(false);

    this.api
      .createChannel(this.channelName, this.channelDescription, this.cityId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (channel) => {
          this.busy.set(false);
          this.channelName = '';
          this.channelDescription = '';
          this.cityId = '';
          this.loadChannels(0);
          this.openChannel(channel);
        },
        error: (error: HttpErrorResponse) => {
          this.busy.set(false);
          this.channelNameTaken.set(error.status === 409);
          this.error.set(error.status !== 409);
        },
      });
  }

  membership(channel: Channel): void {
    if (this.busy()) {
      return;
    }

    this.busy.set(true);
    this.error.set(false);

    const request = channel.joined
      ? this.api.leave(channel.id)
      : this.api.join(channel.id);

    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.busy.set(false);
        const updated: Channel = { ...channel, joined: !channel.joined };

        this.channels.update((items) =>
          items.map((item) => (item.id === channel.id ? updated : item)),
        );

        const isSelected = this.selected()?.id === channel.id;
        if (updated.joined || isSelected) {
          this.openChannel(updated);
        }
      },
      error: () => {
        this.busy.set(false);
        this.error.set(true);
      },
    });
  }

  openChannel(channel: Channel, page = 0): void {
    this.selected.set(channel);
    this.detail.set(null);
    this.discussions.set([]);
    this.discussionPage.set(page);
    this.discussionPages.set(0);
    this.discussionsLoading.set(false);
    this.threadLoading.set(false);
    this.activeDiscussionId = null;

    if (!channel.joined) {
      return;
    }

    this.discussionsLoading.set(true);
    this.error.set(false);

    this.api
      .discussions(channel.id, page)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          if (this.selected()?.id !== channel.id) {
            return;
          }
          this.discussions.set(result.content);
          this.discussionPage.set(result.page);
          this.discussionPages.set(result.totalPages);
          this.discussionsLoading.set(false);
        },
        error: () => {
          if (this.selected()?.id !== channel.id) {
            return;
          }
          this.error.set(true);
          this.discussionsLoading.set(false);
        },
      });
  }

  createDiscussion(): void {
    const channel = this.selected();
    if (
      !channel?.joined ||
      this.busy() ||
      !this.discussionTitle.trim() ||
      !this.discussionBody.trim()
    ) {
      return;
    }

    this.busy.set(true);
    this.error.set(false);

    this.api
      .createDiscussion(channel.id, this.discussionTitle, this.discussionBody)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (discussion) => {
          this.busy.set(false);
          this.discussionTitle = '';
          this.discussionBody = '';
          if (this.selected()?.id === channel.id) {
            this.openChannel(channel);
            this.openDiscussion(discussion.id);
          }
        },
        error: () => {
          this.busy.set(false);
          this.error.set(true);
        },
      });
  }

  openDiscussion(id: string): void {
    const channelId = this.selected()?.id;
    if (!channelId) {
      return;
    }

    this.activeDiscussionId = id;
    this.threadLoading.set(true);
    this.error.set(false);

    this.api
      .discussion(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (detail) => {
          if (this.selected()?.id !== channelId || this.activeDiscussionId !== id) {
            return;
          }
          this.detail.set(detail);
          this.threadLoading.set(false);
        },
        error: () => {
          if (this.selected()?.id !== channelId || this.activeDiscussionId !== id) {
            return;
          }
          this.error.set(true);
          this.threadLoading.set(false);
        },
      });
  }

  reply(): void {
    const currentDetail = this.detail();
    if (!currentDetail || this.busy() || !this.replyBody.trim()) {
      return;
    }

    this.busy.set(true);
    this.error.set(false);

    this.api
      .reply(currentDetail.discussion.id, this.replyBody)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (newReply) => {
          this.busy.set(false);
          this.replyBody = '';
          if (this.detail()?.discussion.id === currentDetail.discussion.id) {
            this.detail.set({
              discussion: currentDetail.discussion,
              replies: [...currentDetail.replies, newReply],
            });
          }
        },
        error: () => {
          this.busy.set(false);
          this.error.set(true);
        },
      });
  }

  formatDate(createdAt: string): string {
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
  }
}
