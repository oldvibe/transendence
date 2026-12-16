/**
 * Community page component (`/community`).
 *
 * Brings together four main features on one screen:
 * 1. Community Channels (browse, join/leave, and create city-based channels)
 * 2. Channel Discussions & Replies (read threads and post replies inside joined channels)
 * 3. Friends Panel (`<app-friends-panel>`) on the left column
 * 4. Live Global Chat (`<app-global-chat>`) on the sticky right sidebar
 *
 * Clicking any user in Global Chat or Friends Panel switches temporarily to `<app-user-profile>`.
 */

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

  /** Tracks the discussion ID currently being loaded so out-of-order responses are ignored. */
  private activeDiscussionId: string | null = null;

  // --- Channel, discussion, and profile data signals ---
  /** Current page of community channels. */
  readonly channels = signal<Channel[]>([]);
  /** Optional list of host cities shown when creating a channel. */
  readonly cities = signal<City[]>([]);
  /** Channel currently selected by the user, or `null`. */
  readonly selected = signal<Channel | null>(null);
  /** Discussions inside the selected channel. */
  readonly discussions = signal<Discussion[]>([]);
  /** Currently opened discussion thread + its replies, or `null`. */
  readonly detail = signal<DiscussionDetail | null>(null);
  /** User profile currently open, or `null` when showing the main community grid. */
  readonly selectedProfile = signal<CommunityUserProfile | null>(null);

  // --- Loading, action, and pagination state ---
  /** True while loading the list of channels. */
  readonly loading = signal(false);
  /** True while creating a channel/discussion/reply or joining/leaving a channel. */
  readonly busy = signal(false);
  /** True if a channel/discussion request failed (shows the top error banner). */
  readonly error = signal(false);
  /** True while loading discussions for the selected channel. */
  readonly discussionsLoading = signal(false);
  /** True while loading a discussion thread and its replies. */
  readonly threadLoading = signal(false);

  /** Zero-based current page index for channels. */
  readonly channelPage = signal(0);
  /** Total pages available for channels. */
  readonly channelPages = signal(0);
  /** Zero-based current page index for discussions inside the selected channel. */
  readonly discussionPage = signal(0);
  /** Total pages available for discussions inside the selected channel. */
  readonly discussionPages = signal(0);

  /** The last channel name was refused because another channel already has it. */
  readonly channelNameTaken = signal(false);

  // --- Form inputs (two-way bound with `[(ngModel)]`) ---
  channelName = '';
  channelDescription = '';
  cityId = '';
  discussionTitle = '';
  discussionBody = '';
  replyBody = '';

  /** Loads the first page of channels and the cities dropdown when the page opens. */
  ngOnInit(): void {
    this.loadChannels();
    this.loadCities();
  }

  /** Returns the signed-in user's ID, or `null` if not loaded yet. */
  currentUserId(): string | null {
    return this.auth.currentUser()?.id ?? null;
  }

  /** Checks live online presence for `userId`. */
  isOnline(userId: string): boolean {
    return this.api.isOnline(userId);
  }

  /**
   * Opens `<app-user-profile>` when clicking a sender in Global Chat.
   * Uses `auth.currentUser()` for our own profile, or asks `FriendsPanel` to look up
   * cached friend/request details for other users.
   */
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

  /** Retries loading the current channel page (and cities if they failed earlier). */
  retry(): void {
    this.loadChannels(this.channelPage());
    if (!this.cities().length) {
      this.loadCities();
    }
  }

  /** Loads host cities for the optional "City" select inside the Create Channel form. */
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

  /** Fetches one paginated page of community channels and syncs the selected channel if needed. */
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

          // Keep the currently selected channel up to date after refreshing.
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

  /** Creates a new community channel, clears the form, reloads page 0, and opens the new channel. */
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

  /** Joins or leaves `channel` and updates the channel list + selected panel state. */
  membership(channel: Channel): void {
    if (this.busy()) {
      return;
    }

    this.busy.set(true);
    this.error.set(false);

    const request = channel.joined ? this.api.leave(channel.id) : this.api.join(channel.id);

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

  /** Opens a channel and loads its discussions (if the user has joined it). */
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

  /** Creates a new discussion inside the selected joined channel and opens it. */
  createDiscussion(): void {
    const channel = this.selected();
    if (!channel?.joined || this.busy()) {
      return;
    }
    if (!this.discussionTitle.trim() || !this.discussionBody.trim()) {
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

  /** Opens a discussion thread and loads its replies, ignoring stale out-of-order responses. */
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
          // Ignore this response if the user already switched to a different channel or discussion.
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

  /** Posts a reply to the currently open discussion thread and appends it locally. */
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

  /** Formats an ISO timestamp into a readable date + time string, or empty if invalid. */
  formatDate(createdAt: string): string {
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
  }
}
