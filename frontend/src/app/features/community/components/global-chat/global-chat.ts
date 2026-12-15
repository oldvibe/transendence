import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { Client } from '@stomp/stompjs';
import { ChatMessage, CommunityService } from '../../community.service';

@Component({
  selector: 'app-global-chat',
  imports: [FormsModule, TranslocoDirective],
  templateUrl: './global-chat.html',
  styleUrl: './global-chat.scss',
})
export class GlobalChat implements OnInit {
  private readonly api = inject(CommunityService);
  private readonly destroyRef = inject(DestroyRef);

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
          }
        } catch {
          this.sendError.set(true);
        }
      });

      this.loadLatest();
    };

    client.onStompError = () => {
      this.status.set('disconnected');
      this.sendError.set(true);
    };

    client.onWebSocketClose = () => {
      this.status.set('disconnected');
    };

    client.onWebSocketError = () => {
      this.status.set('disconnected');
    };

    this.client = client;
    client.activate();

    this.destroyRef.onDestroy(() => {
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
          } else {
            this.loadHistory(lastPage);
          }
        },
        error: () => {
          this.historyError.set(true);
          this.historyLoading.set(false);
        },
      });
  }

  loadHistory(page: number): void {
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

  formatTime(createdAt: string): string {
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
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
