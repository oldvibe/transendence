
import { HttpErrorResponse } from '@angular/common/http';
import { ErrorResponse} from './auth.models'
import { LogoutReason } from './auth.models'

export const LOGOUT_REASONS_KEYS: Record<LogoutReason, string> = {
  'AUTH_REQUIRED': 'auth.logoutReasons.authRequired',
  'SESSION_EXPIRED': 'auth.logoutReasons.sessionExpired',
  '2FA_REQUIRED': 'auth.logoutReasons.twoFactorRequired',
  'SESSION_CHECK': 'auth.logoutReasons.sessionCheck'
};

export function readBackendError(error: HttpErrorResponse): ErrorResponse | null {
  if (error.error && typeof error.error === 'object' && 'message' in error.error) {
    return error.error as ErrorResponse;
  }
  return null;
}