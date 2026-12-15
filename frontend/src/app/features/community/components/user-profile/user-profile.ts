/**
 * Community User Profile view component (`<app-user-profile>`).
 *
 * Shown when a user clicks someone in Global Chat or in their Friends Panel.
 * Displays:
 * - Avatar, display name, online status dot/badge, and friendship relationship label
 * - Context-sensitive action buttons (Remove friend, Accept/Reject request, or Add friend)
 * - Up to 10 most recent global chat messages from that user
 */

import { Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChatMessage } from '../../community.service';

/** Profile data passed into `<app-user-profile>`. */
export interface CommunityUserProfile {
  /** User ID. */
  id: string;
  /** Display name. */
  displayName: string;
  /** Profile picture URL, or `null` to show the first-letter fallback. */
  image: string | null;
  /** Whether the user is an anonymous/guest user. */
  anonymous: boolean;
  /** Optional ISO date string showing when two users became friends. */
  createdAt?: string;
}

/** Possible relationship states between the current user and the viewed profile. */
export type ProfileRelation = 'SELF' | 'FRIEND' | 'RECEIVED' | 'SENT' | 'NONE';

@Component({
  selector: 'app-user-profile',
  imports: [TranslocoDirective],
  templateUrl: './user-profile.html',
  styleUrl: './user-profile.scss',
})
export class UserProfile {
  // --- Inputs from parent component ---
  /** The user profile currently being viewed. */
  readonly profile = input.required<CommunityUserProfile>();
  /** True if the user is currently online in Global Chat. */
  readonly online = input(false);
  /** Relationship between the current user and this profile. */
  readonly relation = input<ProfileRelation>('NONE');
  /** True while a friend action is running (disables action buttons). */
  readonly busy = input(false);
  /** All loaded global chat messages (used to show recent messages and confirm chat discovery). */
  readonly chatMessages = input<ChatMessage[]>([]);

  // --- Outputs emitted to parent component ---
  /** Fired when the user clicks "Back to community". */
  readonly close = output<void>();
  /** Fired with the viewed user's ID when clicking "Add friend". */
  readonly addFriend = output<string>();
  /** Fired when clicking "Accept request". */
  readonly acceptRequest = output<void>();
  /** Fired when clicking "Reject". */
  readonly rejectRequest = output<void>();
  /** Fired with the viewed user's ID when clicking "Remove friend". */
  readonly removeFriend = output<string>();

  /** Returns the uppercase first letter of the user's name for the fallback avatar circle. */
  initial(): string {
    const name = this.profile().displayName.trim();
    return name ? name[0].toUpperCase() : '?';
  }

  /**
   * Users can only be added as friends if they have no existing relation (`NONE`)
   * AND they were found in Global Chat (meaning they have at least one message there).
   */
  canAddFromChat(): boolean {
    const userId = this.profile().id;
    if (this.relation() !== 'NONE') {
      return false;
    }
    return this.chatMessages().some((msg) => msg.senderId === userId);
  }

  /** Returns the viewed user's 10 newest global chat messages (newest first). */
  recentMessages(): ChatMessage[] {
    const userId = this.profile().id;
    const allByUser = this.chatMessages().filter((msg) => msg.senderId === userId);
    const latestTen = allByUser.slice(-10);
    return latestTen.reverse();
  }

  /** Formats a date string (such as `createdAt`) into a short calendar date, or empty if invalid. */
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

  /** Formats a message timestamp into a readable date + time string, or empty if invalid. */
  formatTime(dateText: string): string {
    const date = new Date(dateText);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
  }
}
