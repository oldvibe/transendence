/**
 * Global Chat component (`<app-global-chat>`).
 *
 * Connects to the backend STOMP WebSocket (`/ws`) to:
 * - Receive and send live global chat messages (`/topic/global-chat`, `/app/chat/global`)
 * - Track online/offline presence (`/topic/global-presence` + initial `/api/v1/chat/global/online`)
 * - Load paginated message history (newest page first, with an "Older messages" button)
 * - Let users click a sender to view their profile or click "+ Friend" directly from chat
 */

import {
  Component,
  DestroyRef,
  ElementRef,
  inject,
  input,
  OnInit,
  output,
  signal,
  ViewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { Client } from '@stomp/stompjs';
import { ChatMessage, CommunityService, PresenceEvent } from '../../community.service';
import { ProfileRelation } from '../user-profile/user-profile';

/** Data emitted when clicking a chat sender's name/avatar to open their profile. */
export interface ChatUserSelection {
  /** Sender's user ID. */
  id: string;
  /** Sender's display name. */
  displayName: string;
}

@Component({
  selector: 'app-global-chat',
  imports: [FormsModule, TranslocoDirective],
  templateUrl: './global-chat.html',
  styleUrl: './global-chat.scss',
})
export class GlobalChat implements OnInit {
  private readonly api = inject(CommunityService);
  private readonly destroyRef = inject(DestroyRef);

  /** Reference to the scrollable `.chat-messages` container so we can scroll to the newest message. */
  @ViewChild('chatBox') chatBox?: ElementRef<HTMLElement>;

  // --- Inputs & Outputs ---
  /** ID of the currently signed-in user (used to highlight own messages and hide "+ Friend" on them). */
  readonly currentUserId = input<string | null>(null);
  /** Map of `{ [userId]: avatarUrl }` supplied by `FriendsPanel` so friends show their avatars in chat. */
  readonly avatarByUserId = input<Record<string, string | null>>({});
  /** Map of `{ [userId]: relation }` supplied by `FriendsPanel` to hide "+ Friend" when already friends or pending. */
  readonly relationByUserId = input<Record<string, ProfileRelation>>({});
  /** Emitted with a sender's user ID when clicking "+ Friend" in the chat. */
  readonly addFriend = output<string>();
  /** Emitted when clicking a message sender to open their `UserProfile`. */
  readonly openProfile = output<ChatUserSelection>();

  /** Active STOMP WebSocket client instance. */
  private client?: Client;
  /** Stores the page number that last failed to load so "Retry" retries that exact page. */
  private failedPage: number | null = null;

  // --- Chat UI state signals ---
  /** All loaded + live chat messages, sorted oldest-to-newest. */
  readonly messages = signal<ChatMessage[]>([]);
  /** WebSocket connection status shown in the header badge. */
  readonly status = signal<'connecting' | 'connected' | 'disconnected'>('connecting');
  /** True while loading a page of chat history. */
  readonly historyLoading = signal(false);
  /** True if loading chat history failed. */
  readonly historyError = signal(false);
  /** True if sending or receiving a WebSocket message failed. */
  readonly sendError = signal(false);
  /** Page index of the oldest history page currently loaded (when > 0, "Older messages" is shown). */
  readonly historyPage = signal(0);

  /** Two-way bound text inside the chat message input box. */
  message = '';

  /** Opens the WebSocket connection, subscribes to chat & presence topics, and registers cleanup. */
  ngOnInit(): void {
    const scheme = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const brokerUrl = `${scheme}//${window.location.host}/ws`;

    const client = this.createClient(brokerUrl);

    client.beforeConnect = () => {
      this.status.set('connecting');
    };

    client.onConnect = () => {
      this.status.set('connected');
      this.sendError.set(false);

      // Listen for new messages broadcast to everyone in global chat.
      client.subscribe('/topic/global-chat', (frame) => {
        try {
          const incoming = JSON.parse(frame.body) as ChatMessage;
          if (incoming.id && incoming.content) {
            this.addMessages([incoming]);
            this.scrollToBottom();
          }
        } catch {
          this.sendError.set(true);
        }
      });

      // Listen for live ONLINE / OFFLINE status updates.
      client.subscribe('/topic/global-presence', (frame) => {
        try {
          const event = JSON.parse(frame.body) as PresenceEvent;
          if (event.userId && event.status) {
            this.api.setPresence(event);
          }
        } catch {
          // Ignore malformed presence frame so chat continues normally.
        }
      });

      this.loadOnlineUsers();
      this.loadLatest();
    };

    client.onStompError = () => {
      this.status.set('disconnected');
      this.sendError.set(true);
      this.api.clearPresence();
    };

    client.onWebSocketClose = () => {
      this.status.set('disconnected');
      this.api.clearPresence();
    };

    client.onWebSocketError = () => {
      this.status.set('disconnected');
      this.api.clearPresence();
    };

    this.client = client;
    client.activate();

    // Cleanly disconnect WebSocket and clear presence when the user leaves Community.
    this.destroyRef.onDestroy(() => {
      this.api.clearPresence();
      client.deactivate();
    });
  }

  /** Creates the STOMP client (extracted into a `protected` method so unit tests can mock it). */
  protected createClient(brokerURL: string): Client {
    return new Client({
      brokerURL,
      reconnectDelay: 5000,
      heartbeatIncoming: 0,
      heartbeatOutgoing: 0,
    });
  }

  /** Sends the typed message over STOMP if it is non-empty, <= 2000 chars, and connected. */
  send(): void {
    const content = this.message.trim();
    if (!content || content.length > 2000 || !this.client?.connected) {
      return;
    }

    this.sendError.set(false);

    try {
      this.client.publish({
        destination: '/app/chat/global',
        headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ content }),
      });
      this.message = '';
    } catch {
      this.sendError.set(true);
    }
  }

  /**
   * Loads the newest page of chat history.
   * Since page 0 tells us `totalPages`, if there are multiple pages we fetch `totalPages - 1`
   * so the user immediately sees the most recent messages.
   */
  loadLatest(): void {
    this.failedPage = null;
    this.historyLoading.set(true);
    this.historyError.set(false);

    this.api
      .history(0)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (page) => {
          const lastPage = Math.max(0, page.totalPages - 1);
          if (lastPage === 0) {
            this.historyPage.set(0);
            this.addMessages(page.content);
            this.historyLoading.set(false);
            this.scrollToBottom();
          } else {
            this.loadHistory(lastPage, true);
          }
        },
        error: () => {
          this.historyError.set(true);
          this.historyLoading.set(false);
        },
      });
  }

  /** Loads one specific page of chat history (used for both newest page and "Older messages"). */
  loadHistory(page: number, scrollDown = false): void {
    if (page < 0) {
      return;
    }

    this.failedPage = page;
    this.historyLoading.set(true);
    this.historyError.set(false);

    this.api
      .history(page)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.failedPage = null;
          this.historyPage.set(result.page);
          this.addMessages(result.content);
          this.historyLoading.set(false);
          if (scrollDown) {
            this.scrollToBottom();
          }
        },
        error: () => {
          this.historyError.set(true);
          this.historyLoading.set(false);
        },
      });
  }

  /** Retries whichever history call failed last. */
  retryHistory(): void {
    if (this.failedPage !== null) {
      this.loadHistory(this.failedPage);
    } else {
      this.loadLatest();
    }
  }

  /** Checks whether `userId` is currently online. */
  isOnline(userId: string): boolean {
    return this.api.isOnline(userId);
  }

  /** True if the message was sent by the signed-in user. */
  isOwnMessage(senderId: string): boolean {
    const me = this.currentUserId();
    return Boolean(me && me === senderId);
  }

  /**
   * True if "+ Friend" should be shown next to a message:
   * only for other signed-in users who are not already friends and have no pending request.
   */
  canAddFriend(senderId: string): boolean {
    const me = this.currentUserId();
    if (!me || me === senderId) {
      return false;
    }
    const relation = this.relationByUserId()[senderId] ?? 'NONE';
    return relation === 'NONE';
  }

  /** Looks up the cached avatar URL for `userId`, or `null` if none is available. */
  avatarFor(userId: string): string | null {
    return this.avatarByUserId()[userId] ?? null;
  }

  /** Returns the uppercase first letter of `name` for fallback avatar circles. */
  initialFor(name: string): string {
    const clean = name.trim();
    return clean ? clean[0].toUpperCase() : '?';
  }

  /** Emits `openProfile` when the user clicks a sender's name/avatar in chat. */
  viewProfile(item: ChatMessage): void {
    this.openProfile.emit({
      id: item.senderId,
      displayName: item.senderName,
    });
  }

  /** Formats an ISO timestamp into a short `HH:MM` clock label, or empty if invalid. */
  formatTime(createdAt: string): string {
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  /** Marks users who were already online before we connected (presence topic only broadcasts later changes). */
  private loadOnlineUsers(): void {
    this.api
      .onlineUsers()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (users) => {
          for (const user of users) {
            this.api.setPresence(user);
          }
        },
        error: () => {
          // Presence is optional: the chat still works, and later changes still arrive.
        },
      });
  }

  /** Scrolls the chat log to the bottom after Angular finishes rendering new messages. */
  private scrollToBottom(): void {
    setTimeout(() => {
      const box = this.chatBox?.nativeElement;
      if (box) {
        box.scrollTop = box.scrollHeight;
      }
    }, 0);
  }

  /** Merges `incoming` messages without duplicates and keeps them sorted chronologically. */
  private addMessages(incoming: ChatMessage[]): void {
    const combined = [...this.messages()];

    for (const msg of incoming) {
      const alreadyExists = combined.some((item) => item.id === msg.id);
      if (!alreadyExists) {
        combined.push(msg);
      }
    }

    combined.sort((a, b) => a.createdAt.localeCompare(b.createdAt));
    this.messages.set(combined);
  }
}
