/**
 * ============================================================================
 * Mini Documentation — admin.model.ts
 * ============================================================================
 * Purpose:
 *   Defines the TypeScript types used by the Admin feature, aligned with
 *   the Admin API Guide (`/api/v1/admin/**`).
 *
 * Main Types:
 *   - `AdminUser`          -> Extends `User` with optional `enabled` flag
 *                             used by account enable/disable endpoints.
 *   - `AdminUsersResponse` -> Supports standard `PageResponse<AdminUser>`
 *                             (plus a plain `AdminUser[]` fallback).
 *   - `UserStatusPayload`  -> Body sent to `PATCH /api/v1/admin/users/:id/status`.
 *   - `AdminPanelMode`     -> Which view the bottom inspector card shows.
 * ============================================================================
 */

import { User } from '@/core/auth/auth.models';
import { PageResponse } from '@/shared/models/page-response';

/**
 * User row returned by admin endpoints.
 * `enabled` may be `true` (active), `false` (disabled), or `undefined`
 * if an older backend DTO omits it.
 */
export interface AdminUser extends User {
  enabled?: boolean;
}

/**
 * Response shape for `GET /api/v1/admin/users?page=0&size=20&search=...`.
 * Supports standard Spring pagination (`PageResponse<AdminUser>`)
 * or a plain array (`AdminUser[]`).
 */
export type AdminUsersResponse = PageResponse<AdminUser> | AdminUser[];

/**
 * Request body for `PATCH /api/v1/admin/users/:id/status`.
 */
export interface UserStatusPayload {
  enabled: boolean;
}

/**
 * Controls what the inspector panel displays when a row is selected:
 * - `'details'` : Raw account metadata (ID, email, roles, status, 2FA, anonymous).
 * - `'profile'` : Visual profile card (avatar/initial, name, email, roles).
 * - `null`      : Panel is closed.
 */
export type AdminPanelMode = 'details' | 'profile' | null;
