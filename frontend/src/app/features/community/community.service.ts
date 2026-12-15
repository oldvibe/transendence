import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { PageResponse } from '@/shared/models/page-response';

export interface Channel {
  id: string;
  name: string;
  description: string | null;
  cityId: string | null;
  cityName: string | null;
  createdBy?: string | null;
  createdAt?: string;
  joined: boolean;
}

export interface Discussion {
  id: string;
  channelId: string;
  authorId?: string;
  authorName: string;
  title: string;
  body: string;
  createdAt: string;
}

export interface Reply {
  id: string;
  authorId?: string;
  authorName: string;
  body: string;
  createdAt: string;
}

export interface DiscussionDetail {
  discussion: Discussion;
  replies: Reply[];
}

export interface ChatMessage {
  id: string;
  conversationId: string;
  senderId: string;
  senderName: string;
  content: string;
  createdAt: string;
}

export type PresenceStatus = 'ONLINE' | 'OFFLINE';

export interface PresenceEvent {
  userId: string;
  displayName: string;
  status: PresenceStatus;
}

@Injectable({ providedIn: 'root' })
export class CommunityService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/v1/community';

  // Live online/offline state keyed by userId from /topic/global-presence
  readonly presenceByUserId = signal<Record<string, PresenceStatus>>({});

  setPresence(event: PresenceEvent): void {
    const current = this.presenceByUserId();
    this.presenceByUserId.set({
      ...current,
      [event.userId]: event.status,
    });
  }

  clearPresence(): void {
    this.presenceByUserId.set({});
  }

  isOnline(userId: string): boolean {
    return this.presenceByUserId()[userId] === 'ONLINE';
  }

  channels(page = 0) {
    return this.http.get<PageResponse<Channel>>(`${this.base}/channels`, {
      params: { page, size: 20 },
    });
  }

  createChannel(name: string, description: string, cityId: string) {
    return this.http.post<Channel>(`${this.base}/channels`, {
      name: name.trim(),
      description: description.trim() || null,
      cityId: cityId || null,
    });
  }

  join(id: string) {
    return this.http.post<void>(
      `${this.base}/channels/${encodeURIComponent(id)}/members`,
      null,
    );
  }

  leave(id: string) {
    return this.http.delete<void>(
      `${this.base}/channels/${encodeURIComponent(id)}/members/me`,
    );
  }

  discussions(id: string, page = 0) {
    return this.http.get<PageResponse<Discussion>>(
      `${this.base}/channels/${encodeURIComponent(id)}/discussions`,
      { params: { page, size: 20 } },
    );
  }

  createDiscussion(id: string, title: string, body: string) {
    return this.http.post<Discussion>(
      `${this.base}/channels/${encodeURIComponent(id)}/discussions`,
      { title: title.trim(), body: body.trim() },
    );
  }

  discussion(id: string) {
    return this.http.get<DiscussionDetail>(
      `${this.base}/discussions/${encodeURIComponent(id)}`,
    );
  }

  reply(id: string, body: string) {
    return this.http.post<Reply>(
      `${this.base}/discussions/${encodeURIComponent(id)}/replies`,
      { body: body.trim() },
    );
  }

  /** Everyone connected to the global chat right now. */
  onlineUsers() {
    return this.http.get<PresenceEvent[]>('/api/v1/chat/global/online');
  }

  history(page = 0) {
    return this.http.get<PageResponse<ChatMessage>>('/api/v1/chat/global/messages', {
      params: { page, size: 50 },
    });
  }
}
