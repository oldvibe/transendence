/**
 * HTTP and presence state service for the Community feature.
 *
 * Handles:
 * - Community channels (listing, creating, joining, leaving)
 * - Discussions and replies inside joined channels
 * - Global chat history and initial online users list
 * - Live online/offline presence map shared across Community components
 */

import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { PageResponse } from '@/shared/models/page-response';

/** A community channel (topic room, optionally tied to a host city). */
export interface Channel {
  /** Unique channel ID. */
  id: string;
  /** Display name of the channel. */
  name: string;
  /** Optional channel description, or `null`. */
  description: string | null;
  /** Optional linked host city ID, or `null`. */
  cityId: string | null;
  /** Optional linked host city name, or `null`. */
  cityName: string | null;
  /** ID of the user who created the channel. */
  createdBy?: string | null;
  /** ISO timestamp when the channel was created. */
  createdAt?: string;
  /** Whether the currently signed-in user is a member of this channel. */
  joined: boolean;
}

/** A discussion thread summary shown inside a channel. */
export interface Discussion {
  /** Unique discussion ID. */
  id: string;
  /** Parent channel ID. */
  channelId: string;
  /** Optional ID of the thread's author. */
  authorId?: string;
  /** Display name of the author. */
  authorName: string;
  /** Discussion headline. */
  title: string;
  /** Discussion body text. */
  body: string;
  /** ISO timestamp when the discussion was posted. */
  createdAt: string;
}

/** A single reply posted under a discussion thread. */
export interface Reply {
  /** Unique reply ID. */
  id: string;
  /** Optional ID of the reply author. */
  authorId?: string;
  /** Display name of the author. */
  authorName: string;
  /** Reply text body. */
  body: string;
  /** ISO timestamp when the reply was posted. */
  createdAt: string;
}

/** Full discussion thread together with all of its replies. */
export interface DiscussionDetail {
  /** The main discussion post. */
  discussion: Discussion;
  /** List of replies in chronological order. */
  replies: Reply[];
}

/** One message sent in the live Global Chat. */
export interface ChatMessage {
  /** Unique message ID. */
  id: string;
  /** Conversation ID (global chat room). */
  conversationId: string;
  /** User ID of the sender. */
  senderId: string;
  /** Display name of the sender. */
  senderName: string;
  /** Message text content. */
  content: string;
  /** ISO timestamp when the message was sent. */
  createdAt: string;
}

/** Whether a user is currently connected to global chat or disconnected. */
export type PresenceStatus = 'ONLINE' | 'OFFLINE';

/** Presence event received from `/api/v1/chat/global/online` or WebSocket `/topic/global-presence`. */
export interface PresenceEvent {
  /** User ID whose status changed. */
  userId: string;
  /** Display name of that user. */
  displayName: string;
  /** Current connection status. */
  status: PresenceStatus;
}

@Injectable({ providedIn: 'root' })
export class CommunityService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/v1/community';

  /**
   * Shared map of `{ [userId]: 'ONLINE' | 'OFFLINE' }`.
   * Updated by `GlobalChat` and read by `FriendsPanel`, `UserProfile`, and `Community`.
   */
  readonly presenceByUserId = signal<Record<string, PresenceStatus>>({});

  /** Stores or updates a user's online/offline status in the shared presence map. */
  setPresence(event: PresenceEvent): void {
    const current = this.presenceByUserId();
    this.presenceByUserId.set({
      ...current,
      [event.userId]: event.status,
    });
  }

  /** Resets the presence map (called when the WebSocket disconnects or closes). */
  clearPresence(): void {
    this.presenceByUserId.set({});
  }

  /** Returns `true` if `userId` is currently marked `'ONLINE'`. */
  isOnline(userId: string): boolean {
    return this.presenceByUserId()[userId] === 'ONLINE';
  }

  /** Fetches one paginated page of community channels. */
  channels(page = 0) {
    return this.http.get<PageResponse<Channel>>(`${this.base}/channels`, {
      params: { page, size: 20 },
    });
  }

  /** Creates a new community channel (trims text and sends `null` for blank optional fields). */
  createChannel(name: string, description: string, cityId: string) {
    return this.http.post<Channel>(`${this.base}/channels`, {
      name: name.trim(),
      description: description.trim() || null,
      cityId: cityId || null,
    });
  }

  /** Joins a channel so the current user can read and post discussions in it. */
  join(id: string) {
    const safeId = encodeURIComponent(id);
    return this.http.post<void>(`${this.base}/channels/${safeId}/members`, null);
  }

  /** Leaves a channel that the current user previously joined. */
  leave(id: string) {
    const safeId = encodeURIComponent(id);
    return this.http.delete<void>(`${this.base}/channels/${safeId}/members/me`);
  }

  /** Fetches one paginated page of discussions inside a joined channel. */
  discussions(id: string, page = 0) {
    const safeId = encodeURIComponent(id);
    return this.http.get<PageResponse<Discussion>>(`${this.base}/channels/${safeId}/discussions`, {
      params: { page, size: 20 },
    });
  }

  /** Posts a new discussion thread in a joined channel. */
  createDiscussion(id: string, title: string, body: string) {
    const safeId = encodeURIComponent(id);
    return this.http.post<Discussion>(`${this.base}/channels/${safeId}/discussions`, {
      title: title.trim(),
      body: body.trim(),
    });
  }

  /** Fetches a single discussion thread along with all of its replies. */
  discussion(id: string) {
    const safeId = encodeURIComponent(id);
    return this.http.get<DiscussionDetail>(`${this.base}/discussions/${safeId}`);
  }

  /** Posts a reply inside a discussion thread. */
  reply(id: string, body: string) {
    const safeId = encodeURIComponent(id);
    return this.http.post<Reply>(`${this.base}/discussions/${safeId}/replies`, {
      body: body.trim(),
    });
  }

  /** Fetches everyone currently connected to the global chat right now. */
  onlineUsers() {
    return this.http.get<PresenceEvent[]>('/api/v1/chat/global/online');
  }

  /** Fetches one page (50 messages) of past global chat messages. */
  history(page = 0) {
    return this.http.get<PageResponse<ChatMessage>>('/api/v1/chat/global/messages', {
      params: { page, size: 50 },
    });
  }
}
