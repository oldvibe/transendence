
import { Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChatMessage } from '../../community.service';

export interface CommunityUserProfile {
  id: string;
  displayName: string;
  /** Profile picture URL, or `null` to show the first-letter fallback. */
  image: string | null;
  anonymous: boolean;
  createdAt?: string;
}

export type ProfileRelation = 'SELF' | 'FRIEND' | 'RECEIVED' | 'SENT' | 'NONE';

@Component({
  selector: 'app-user-profile',
  imports: [TranslocoDirective],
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

  /** Returns the uppercase first letter of the user's name for the fallback avatar circle. */
  initial(): string {
    const name = this.profile().displayName.trim();
    return name ? name[0].toUpperCase() : '?';
  }

  canAddFromChat(): boolean {
    const userId = this.profile().id;
    if (this.relation() !== 'NONE') {
      return false;
    }
    return this.chatMessages().some((msg) => msg.senderId === userId);
  }

  recentMessages(): ChatMessage[] {
    const userId = this.profile().id;
    const allByUser = this.chatMessages().filter((msg) => msg.senderId === userId);
    const latestTen = allByUser.slice(-10);
    return latestTen.reverse();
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
