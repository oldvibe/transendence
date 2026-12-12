
export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
  termsAccepted: boolean;
}

export const CSRF_HEADER_NAME = 'X-CSRF-Token';

export interface CsrfResponse {
  token: string;
}

export interface RegisterResponse {
  id: string;
  email: string;
  displayName: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface GoogleLoginRequest {
  idToken: string;
}

export interface TwoFactorChallengeResponse {
  twoFactorRequired: true;
  twoFactorToken: string;
}

export type AuthResponse =  TwoFactorChallengeResponse | {};

export function isTwoFactorChallengeResponse(response: AuthResponse): response is TwoFactorChallengeResponse {
  return 'twoFactorRequired' in response && response.twoFactorRequired === true;
}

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
