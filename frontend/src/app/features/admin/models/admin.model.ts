
import { Role, User } from '@/core/auth/auth.models';
import { PageResponse } from '@/shared/models/page-response';

export interface AdminUser extends User {
  enabled?: boolean;
  createdAt?: string;
}

export type AdminUsersResponse = PageResponse<AdminUser> | AdminUser[];

/** Categories of user-generated content that admins can moderate. */
export type ModerationType = 'TRIP' | 'CHAT_MESSAGE' | 'DISCUSSION' | 'DISCUSSION_REPLY';

export interface ModerationItem {
  id: string;
  type: ModerationType;
  title: string | null;
  content: string;
  authorId: string;
  /** Display name of the author shown in the moderation table. */
  authorName: string;
  createdAt: string;
  hiddenAt: string | null;
}

export type AdminTab = 'users' | 'moderation';

export type AdminPanelMode = 'details' | 'profile' | null;

export type ModerationFilter = 'all' | 'visible' | 'hidden';

export const MODERATION_TYPES: readonly ModerationType[] = [
  'TRIP',
  'CHAT_MESSAGE',
  'DISCUSSION',
  'DISCUSSION_REPLY',
];

export type { Role };
