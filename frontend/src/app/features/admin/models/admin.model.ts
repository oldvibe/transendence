/**
 * Type definitions and constants for the Admin feature.
 *
 * Keeping data shapes in one file makes it easy to see what the backend API
 * returns and what state the Admin page tracks.
 */

import { Role, User } from '@/core/auth/auth.models';
import { PageResponse } from '@/shared/models/page-response';

/**
 * A user record shown in the admin panel.
 * Extends the shared `User` interface with optional admin-only fields.
 */
export interface AdminUser extends User {
  /** Whether the account is allowed to sign in (`false` means disabled). */
  enabled?: boolean;
  /** ISO timestamp of when the account was created. */
  createdAt?: string;
}

/**
 * The backend can return either a paginated object or a plain array of users,
 * so the API service handles both shapes.
 */
export type AdminUsersResponse = PageResponse<AdminUser> | AdminUser[];

/** Categories of user-generated content that admins can moderate. */
export type ModerationType = 'TRIP' | 'CHAT_MESSAGE' | 'DISCUSSION' | 'DISCUSSION_REPLY';

/** A single piece of content shown in the moderation queue. */
export interface ModerationItem {
  /** Unique identifier of the content item. */
  id: string;
  /** Which feature this content came from (trip, chat message, etc.). */
  type: ModerationType;
  /** Optional title (used by trips and discussions; null for chat/replies). */
  title: string | null;
  /** Main text body of the item. */
  content: string;
  /** ID of the user who created this content. */
  authorId: string;
  /** Display name of the author shown in the moderation table. */
  authorName: string;
  /** ISO timestamp of when the item was created. */
  createdAt: string;
  /** ISO timestamp of when an admin hid the item, or `null` if it is visible. */
  hiddenAt: string | null;
}

/** Top-level tabs on the Admin page. */
export type AdminTab = 'users' | 'moderation';

/** Which side/bottom detail view is open for a selected user, or `null` if closed. */
export type AdminPanelMode = 'details' | 'profile' | null;

/** Visibility filter options in the moderation tab. */
export type ModerationFilter = 'all' | 'visible' | 'hidden';

/** Ordered list of all content types shown in the moderation type dropdown. */
export const MODERATION_TYPES: readonly ModerationType[] = [
  'TRIP',
  'CHAT_MESSAGE',
  'DISCUSSION',
  'DISCUSSION_REPLY',
];

export type { Role };
