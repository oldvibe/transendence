
export interface RegisterRequest {
    email: string;
    password: string;
    displayName: string;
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

export type Role = 'ADMIN' | 'USER';

export interface User {
    id: string;
    email: string;
    displayName: string;
    image: string | null;
    anonymous: boolean;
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
