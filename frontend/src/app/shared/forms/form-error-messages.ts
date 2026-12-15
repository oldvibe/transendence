import type { TranslocoService } from '@jsverse/transloco';
import type { BackendCode } from '@/core/auth/auth.models';

const accountEmail = {
  required: 'auth.shared.errors.emailRequired',
  email: 'auth.shared.errors.emailInvalid',
  notBlank: 'auth.shared.errors.emailBlank',
  notWhitespace: 'auth.shared.errors.emailWhitespace'
};

const accountPassword = {
  required: 'auth.shared.errors.passwordRequired',
  notBlank: 'auth.shared.errors.passwordBlank'
};

export const FORM_ERROR_MESSAGE_KEYS = {
  login: {
    email: {
      required: 'auth.shared.errors.emailRequired',
      email: 'auth.shared.errors.emailInvalid'
    },
    password: {
      required: 'auth.shared.errors.passwordRequired',
      notBlank: 'auth.shared.errors.passwordBlank'
    }
  },
  register: {
    email: {
      required: 'auth.shared.errors.emailRequired',
      email: 'auth.shared.errors.emailInvalid'
    },
    username: {
      required: 'auth.shared.errors.usernameRequired',
      notBlank: 'auth.shared.errors.usernameBlank',
      minlength: 'auth.shared.errors.usernameLength',
      maxlength: 'auth.shared.errors.usernameMaxLength'
    },
    password: {
      required: 'auth.shared.password.required',
      minlength: 'auth.shared.password.minLength',
      notBlank: 'auth.shared.errors.passwordBlank'
    },
    terms: {
      requiredTrue: 'auth.shared.errors.termsAccepted'
    }
  },
  account: {
    displayName: {
      required: 'account.errors.displayNameRequired',
      notBlank: 'account.errors.displayNameBlank',
      notWhitespace: 'account.errors.displayNameWhitespace',
      minlength: 'account.errors.displayNameLength'
    },
    email: accountEmail,
    image: {
      maxlength: 'account.errors.imageLength'
    }
  },
  changeEmail: {
    email: accountEmail,
    password: accountPassword
  },
  changePassword: {
    currentPassword: accountPassword,
    newPassword: {
      required: 'account.errors.passwordRequired',
      minlength: 'auth.register.password.minLength',
      notBlank: 'account.errors.passwordBlank'
    },
    confirmPassword: {
      required: 'account.errors.passwordRequired',
      notBlank: 'account.errors.passwordBlank',
      passwordMismatch: 'account.errors.passwordMismatch'
    }
  },
  deleteAccount: {
    password: accountPassword
  },
  twoFactor: {
    code: {
      required: 'auth.twoFactorVerify.errors.codeRequired',
      pattern: 'auth.twoFactorVerify.errors.codeInvalid'
    }
  }
} as const;

export function translateFormErrorMessages(
  transloco: TranslocoService,
  messageKeys: Readonly<Record<string, string>>
): Record<string, string> {
  const messages: Record<string, string> = {};
  for (const [validator, key] of Object.entries(messageKeys)) {
    messages[validator] = transloco.translate(key);
  }
  return messages;
}

/*
Updated the backend error contract:

Added "success": false to every error response.
Added stable, cause-specific UPPER_SNAKE_CASE codes.
Preserved existing HTTP status codes.
Added specialized auth, validation, token, 2FA, Google, and security mappings.
Focused auth/exception tests pass, and the backend compiles.
Codes added
MISSING_FIELDS — Required email, password, token, or other field is missing.
INVALID_EMAIL — Email format is invalid.
INVALID_PASSWORD — Password does not meet length/complexity requirements.
TERMS_NOT_ACCEPTED — Terms acceptance is required.
INVALID_VALUE — A query or path value has an invalid format/type.
MALFORMED_REQUEST — Request JSON is malformed or unreadable.
MISSING_FILE — No file was included in an upload request.
TOO_LARGE — Uploaded file exceeds the configured size limit.
AUTH_REQUIRED — No authentication token was provided.
USER_NOT_FOUND — Login email does not belong to an account.
WRONG_PASSWORD — Current or login password is incorrect.
USE_GOOGLE_LOGIN — Account has no password and requires Google sign-in.
TWO_FACTOR_REQUIRED — Login requires a 2FA verification step.
TWO_FACTOR_ALREADY_ENABLED — 2FA is already enabled.
TWO_FACTOR_NOT_ENABLED — Attempted operation requires enabled 2FA.
TWO_FACTOR_LOCKED — Too many 2FA attempts temporarily lock the account.
TWO_FACTOR_INVALID_CODE — 2FA verification or recovery code is invalid.
GOOGLE_NOT_CONFIGURED — Google authentication is unavailable server-side.
GOOGLE_LOGIN_INVALID — Google ID token or account identity is invalid.
EMAIL_ALREADY_EXISTS — Registration or email change uses an existing email.
TOKEN_EXPIRED — Access, refresh, or 2FA token has expired.
TOKEN_INVALID — Token signature, format, type, or payload is invalid.
TOKEN_REVOKED — Refresh token was already used or revoked.
FORBIDDEN — Authenticated user lacks permission.
NOT_FOUND — Requested resource or route does not exist.
SERVER_ERROR — Unexpected server-side failure.
*/

const SERVER_ERROR_MESSAGE_CODES: Record<string, string> = {
  'MISSING_FIELDS': 'auth.errors.missingField',
  'INVALID_EMAIL': 'auth.errors.invalidEmail',
  'PASSWORD_TOO_SHORT': 'auth.errors.passwordTooShort',
  'TERMS_NOT_ACCEPTED': 'auth.errors.termsNotAccepted',
  'INVALID_VALUE': 'auth.errors.invalidValue',
  'MALFORMED_REQUEST': 'auth.errors.malformedRequest',
  'MISSING_FILE': 'auth.errors.missingFile',
  'TOO_LARGE': 'auth.errors.tooLarge',
  'AUTH_REQUIRED': 'auth.errors.authRequired',
  'USER_NOT_FOUND': 'auth.errors.userNotFound',
  'WRONG_PASSWORD': 'auth.errors.wrongPassword',
  'USE_GOOGLE_LOGIN': 'auth.errors.useGoogleLogin',
  'TWO_FACTOR_REQUIRED': 'auth.errors.twoFactorRequired',
  'TWO_FACTOR_ALREADY_ENABLED': 'auth.errors.twoFactorAlreadyEnabled',
  'TWO_FACTOR_NOT_ENABLED': 'auth.errors.twoFactorNotEnabled',
  'TWO_FACTOR_LOCKED': 'auth.errors.twoFactorLocked',
  'TWO_FACTOR_INVALID_CODE': 'auth.errors.twoFactorInvalidCode',
  'GOOGLE_NOT_CONFIGURED': 'auth.errors.googleNotConfigured',
  'GOOGLE_LOGIN_INVALID': 'auth.errors.googleLoginInvalid',
  'EMAIL_ALREADY_EXISTS': 'auth.errors.emailAlreadyExists',
  'TOKEN_EXPIRED': 'auth.errors.tokenExpired',
  'TOKEN_INVALID': 'auth.errors.tokenInvalid',
  'TOKEN_REVOKED': 'auth.errors.tokenRevoked',
  'FORBIDDEN': 'auth.errors.forbidden',
  'NOT_FOUND': 'auth.errors.notFound',
  'SERVER_ERROR': 'auth.errors.serverError',
  'UNKNOWN_ERROR': 'auth.errors.unknownError'
};

export function translateServerErrorMessage(code: string, transloco: TranslocoService): string  {
  const message = SERVER_ERROR_MESSAGE_CODES[code.toUpperCase()] || 'auth.errors.unknownError';
  return transloco.translate(message);
}