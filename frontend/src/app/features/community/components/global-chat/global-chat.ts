import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { Client } from '@stomp/stompjs';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';
import { TokenStorage } from '@/core/services/token-storage.service';
import { ChatMessage, CommunityService } from '../../community.service';

@Component({ selector: 'app-global-chat', imports: [FormsModule, TranslocoDirective], templateUrl: './global-chat.html', styleUrl: '../../pages/community/community.scss' })
export class GlobalChat implements OnInit {
  private readonly api = inject(CommunityService);
  private readonly auth = inject(AuthService);
  private readonly tokens = inject(TokenStorage);
  private readonly destroyRef = inject(DestroyRef);
  private client?: Client;
  readonly messages = signal<ChatMessage[]>([]);
  readonly status = signal<'connecting' | 'connected' | 'disconnected'>('connecting');
  readonly historyLoading = signal(false);
  readonly historyError = signal(false);
  readonly sendError = signal(false);
  message = ''; historyPage = 0;

  ngOnInit(): void {
    const scheme = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const client = new Client({
      brokerURL: `${scheme}//${window.location.host}/ws`,
      reconnectDelay: 5000,
      beforeConnect: async () => {
        let token = this.tokens.getAccessToken();
        if (token && this.isExpired(token)) {
          try { token = await firstValueFrom(this.auth.refresh()); } catch { token = null; }
        }
        client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
        this.status.set('connecting');
      },
      onConnect: () => {
        this.status.set('connected'); this.sendError.set(false);
        client.subscribe('/topic/global-chat', frame => {
          try {
            const message = JSON.parse(frame.body) as ChatMessage;
            if (message.id && message.content) this.merge([message]);
          } catch { this.sendError.set(true); }
        });
        this.loadLatest();
      },
      onStompError: () => { this.status.set('disconnected'); this.sendError.set(true); },
      onWebSocketClose: () => this.status.set('disconnected'),
      onWebSocketError: () => this.status.set('disconnected'),
    });
    this.client = client;
    client.activate();
    this.destroyRef.onDestroy(() => { void client.deactivate(); });
  }
  send(): void {
    const content = this.message.trim();
    if (!content || content.length > 2000 || !this.client?.connected) return;
    this.sendError.set(false);
    try { this.client.publish({ destination: '/app/chat/global', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ content }) }); this.message = ''; }
    catch { this.sendError.set(true); }
  }
  loadLatest(): void {
    this.historyLoading.set(true); this.historyError.set(false);
    this.api.history(0).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: page => {
        const latest = Math.max(0, page.totalPages - 1);
        if (latest === 0) { this.historyPage = 0; this.merge(page.content); this.historyLoading.set(false); }
        else this.loadHistory(latest);
      },
      error: () => { this.historyError.set(true); this.historyLoading.set(false); },
    });
  }
  loadHistory(page: number): void {
    if (page < 0) return;
    this.historyLoading.set(true); this.historyError.set(false);
    this.api.history(page).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: result => { this.historyPage = result.page; this.merge(result.content); this.historyLoading.set(false); },
      error: () => { this.historyError.set(true); this.historyLoading.set(false); },
    });
  }
  private merge(incoming: ChatMessage[]): void {
    this.messages.update(current => [...new Map([...current, ...incoming].map(message => [message.id, message])).values()].sort((a, b) => a.createdAt.localeCompare(b.createdAt) || a.id.localeCompare(b.id)));
  }
  private isExpired(token: string): boolean {
    try { const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))); return typeof payload.exp === 'number' && payload.exp * 1000 <= Date.now() + 10_000; }
    catch { return true; }
  }
}
