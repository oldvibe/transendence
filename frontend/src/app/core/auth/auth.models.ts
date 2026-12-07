
export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
  termsAccepted: boolean;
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

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface GoogleLoginRequest {
  idToken: string;
}

export interface TwoFactorChallengeResponse {
  twoFactorRequired: true;
  twoFactorToken: string;
}

export type AuthResponse = TokenResponse | TwoFactorChallengeResponse;

export function isTokenResponse(response: AuthResponse): response is TokenResponse {
  return 'accessToken' in response;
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

// This interface represents the structure of an error response returned by the backend API.
export interface ErrorResponse {
  timestamp: string,
  status: number,
  code: string,
  message: string,
  path: string,
  fieldErrors?: Record<string, string>
}
