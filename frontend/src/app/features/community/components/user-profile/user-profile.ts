import { Component, input, output } from '@angular/core';
import { ChatMessage } from '../../community.service';

export interface CommunityUserProfile {
  id: string;
  displayName: string;
  image: string | null;
  anonymous: boolean;
  createdAt?: string;
}

export type ProfileRelation = 'SELF' | 'FRIEND' | 'RECEIVED' | 'SENT' | 'NONE';

@Component({
  selector: 'app-user-profile',
  templateUrl: './user-profile.html',
  styleUrl: './user-profile.scss',
})
export class UserProfile {
  readonly profile = input.required<CommunityUserProfile>();
  readonly online = input(false);
  readonly relation = input<ProfileRelation>('NONE');
  readonly busy = input(false);
  readonly chatMessages = input<ChatMessage[]>([]);

  readonly close = output<void>();
  readonly addFriend = output<string>();
  readonly acceptRequest = output<void>();
  readonly rejectRequest = output<void>();
  readonly removeFriend = output<string>();

  initial(): string {
    const name = this.profile().displayName.trim();
    return name ? name[0].toUpperCase() : '?';
  }

  recentMessages(): ChatMessage[] {
    const userId = this.profile().id;
    return this.chatMessages().filter((msg) => msg.senderId === userId).slice(-10).reverse();
  }

  relationLabel(): string {
    const rel = this.relation();
    if (rel === 'SELF') return 'Your profile';
    if (rel === 'FRIEND') {
      const since = this.formatDate(this.profile().createdAt);
      return since ? `Friends since ${since}` : 'Friends';
    }
    if (rel === 'RECEIVED') return 'Sent you a friend request';
    if (rel === 'SENT') return 'Friend request pending';
    return 'Community member';
  }

  formatDate(dateText?: string): string {
    if (!dateText) {
      return '';
    }
    const date = new Date(dateText);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleDateString([], { year: 'numeric', month: 'short', day: 'numeric' });
  }

  formatTime(dateText: string): string {
    const date = new Date(dateText);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
  }
}
