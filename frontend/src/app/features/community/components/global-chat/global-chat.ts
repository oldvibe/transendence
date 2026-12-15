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

export interface ChatUserSelection {
  id: string;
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

  @ViewChild('chatBox') chatBox?: ElementRef<HTMLElement>;

  readonly currentUserId = input<string | null>(null);
  readonly avatarByUserId = input<Record<string, string | null>>({});
  readonly relationByUserId = input<Record<string, ProfileRelation>>({});
  readonly addFriend = output<string>();
  readonly openProfile = output<ChatUserSelection>();

  private client?: Client;
  private failedPage: number | null = null;

  readonly messages = signal<ChatMessage[]>([]);
  readonly status = signal<'connecting' | 'connected' | 'disconnected'>('connecting');
  readonly historyLoading = signal(false);
  readonly historyError = signal(false);
  readonly sendError = signal(false);
  readonly historyPage = signal(0);

  message = '';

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

      client.subscribe('/topic/global-presence', (frame) => {
        try {
          const event = JSON.parse(frame.body) as PresenceEvent;
          if (event.userId && event.status) {
            this.api.setPresence(event);
          }
        } catch {
          // Ignore malformed presence frame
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

    this.destroyRef.onDestroy(() => {
      this.api.clearPresence();
      client.deactivate();
    });
  }

  protected createClient(brokerURL: string): Client {
    return new Client({
      brokerURL,
      reconnectDelay: 5000,
      heartbeatIncoming: 0,
      heartbeatOutgoing: 0,
    });
  }

  /** Marks the users who were already online: the presence topic only reports later changes. */
  private loadOnlineUsers(): void {
    this.api
      .onlineUsers()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (users) => users.forEach((user) => this.api.setPresence(user)),
        error: () => {
          // Presence is optional: the chat still works, and later changes still arrive.
        },
      });
  }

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

  retryHistory(): void {
    if (this.failedPage !== null) {
      this.loadHistory(this.failedPage);
    } else {
      this.loadLatest();
    }
  }

  isOnline(userId: string): boolean {
    return this.api.isOnline(userId);
  }

  isOwnMessage(senderId: string): boolean {
    const me = this.currentUserId();
    return Boolean(me && me === senderId);
  }

  canAddFriend(senderId: string): boolean {
    const me = this.currentUserId();
    if (!me || me === senderId) {
      return false;
    }
    const relation = this.relationByUserId()[senderId] ?? 'NONE';
    return relation === 'NONE';
  }

  avatarFor(userId: string): string | null {
    return this.avatarByUserId()[userId] ?? null;
  }

  initialFor(name: string): string {
    const clean = name.trim();
    return clean ? clean[0].toUpperCase() : '?';
  }

  viewProfile(item: ChatMessage): void {
    this.openProfile.emit({
      id: item.senderId,
      displayName: item.senderName,
    });
  }

  formatTime(createdAt: string): string {
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  private scrollToBottom(): void {
    setTimeout(() => {
      const box = this.chatBox?.nativeElement;
      if (box) {
        box.scrollTop = box.scrollHeight;
      }
    }, 0);
  }

  private addMessages(incoming: ChatMessage[]): void {
    const current = this.messages();
    const combined = [...current];

    for (const msg of incoming) {
      const exists = combined.some((item) => item.id === msg.id);
      if (!exists) {
        combined.push(msg);
      }
    }

    combined.sort((a, b) => a.createdAt.localeCompare(b.createdAt));
    this.messages.set(combined);
  }
}
