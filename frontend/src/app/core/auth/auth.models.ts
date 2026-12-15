
export const CSRF_HEADER_NAME = 'X-XSRF-TOKEN';

export type LogoutReason = 'AUTH_REQUIRED' | 'SESSION_EXPIRED' | '2FA_REQUIRED' | 'SESSION_CHECK';

export type BackendCode = 'VALIDATION_ERROR';

export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
  termsAccepted: boolean;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface CrsfTokenResponse {

  token: string;
}

export interface GoogleLoginRequest {
  idToken: string;
}

export interface TwoFactorChallengeResponse {
  twoFactorRequired: true;
}

export type AuthResponse = TwoFactorChallengeResponse | {};

export interface TwoFactorSetupResponse {
  secret: string;
  otpauthUri: string;
}

export interface TwoFactorEnableResponse {
  recoveryCodes: string[];
}

export interface TwoFactorCodeRequest {
  code: string;
}

export interface TwoFactorDisableRequest {
  currentPassword: string;
  code: string;
}

export interface ChangeEmailRequest {
  newEmail: string;
  currentPassword: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface DeleteUserRequest {
  currentPassword: string;
}

export type Role = 'ADMIN' | 'USER';

export interface TermsAcceptedContract {
  version: string; // Semantic version string, e.g. "1.0.0"
  acceptedAt: string; // ISO 8601 date string
}

export interface User {
  id: string;
  email: string;
  displayName: string;
  image: string | null;
  anonymous: boolean;
  hasPassword: boolean;
  googleLinked: boolean;
  twoFactorEnabled: boolean;
  roles: Role[];
}

export interface ErrorResponse {
  timestamp: string,
  status: number,
  code: string,
  message: string,
  path: string,
  fieldErrors?: Record<string, string>
}
