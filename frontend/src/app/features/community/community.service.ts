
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
  /** Optional ID of the thread's author. */
  authorId?: string;
  /** Display name of the author. */
  authorName: string;
  title: string;
  body: string;
  createdAt: string;
}

export interface Reply {
  id: string;
  /** Optional ID of the reply author. */
  authorId?: string;
  /** Display name of the author. */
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
    const safeId = encodeURIComponent(id);
    return this.http.post<void>(`${this.base}/channels/${safeId}/members`, null);
  }

  leave(id: string) {
    const safeId = encodeURIComponent(id);
    return this.http.delete<void>(`${this.base}/channels/${safeId}/members/me`);
  }

  discussions(id: string, page = 0) {
    const safeId = encodeURIComponent(id);
    return this.http.get<PageResponse<Discussion>>(`${this.base}/channels/${safeId}/discussions`, {
      params: { page, size: 20 },
    });
  }

  createDiscussion(id: string, title: string, body: string) {
    const safeId = encodeURIComponent(id);
    return this.http.post<Discussion>(`${this.base}/channels/${safeId}/discussions`, {
      title: title.trim(),
      body: body.trim(),
    });
  }

  discussion(id: string) {
    const safeId = encodeURIComponent(id);
    return this.http.get<DiscussionDetail>(`${this.base}/discussions/${safeId}`);
  }

  reply(id: string, body: string) {
    const safeId = encodeURIComponent(id);
    return this.http.post<Reply>(`${this.base}/discussions/${safeId}/replies`, {
      body: body.trim(),
    });
  }

  onlineUsers() {
    return this.http.get<PresenceEvent[]>('/api/v1/chat/global/online');
  }

  history(page = 0) {
    return this.http.get<PageResponse<ChatMessage>>('/api/v1/chat/global/messages', {
      params: { page, size: 50 },
    });
  }
}
