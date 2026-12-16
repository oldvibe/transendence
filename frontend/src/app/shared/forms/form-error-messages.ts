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
      required: 'auth.shared.errors.termsAccepted',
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

/** Text for each code of the backend's `ErrorCode` that the auth and account forms can receive. */
export const SERVER_ERROR_MESSAGE_CODES: Record<string, string> = {
  'MISSING_FIELDS': 'auth.errors.missingField',
  'INVALID_EMAIL': 'auth.errors.invalidEmail',
  'PASSWORD_TOO_SHORT': 'auth.errors.passwordTooShort',
  'PASSWORD_TOO_LONG': 'auth.errors.passwordTooLong',
  'TERMS_NOT_ACCEPTED': 'auth.errors.termsNotAccepted',
  'INVALID_VALUE': 'auth.errors.invalidValue',
  'MALFORMED_REQUEST': 'auth.errors.malformedRequest',
  'MISSING_FILE': 'auth.errors.missingFile',
  'TOO_LARGE': 'auth.errors.tooLarge',
  'IMAGE_REQUIRED': 'auth.errors.missingFile',
  'IMAGE_TOO_LARGE': 'auth.errors.tooLarge',
  'PAYLOAD_TOO_LARGE': 'auth.errors.tooLarge',
  'INVALID_IMAGE': 'account.avatar.invalidFile',
  'UNSUPPORTED_IMAGE_FORMAT': 'account.avatar.invalidFile',
  'IMAGE_DIMENSIONS_TOO_LARGE': 'account.avatar.tooManyPixels',
  'AUTH_REQUIRED': 'auth.errors.authRequired',
  'INVALID_CREDENTIALS': 'auth.errors.invalidCredentials',
  'TOO_MANY_LOGIN_ATTEMPTS': 'auth.errors.tooManyLoginAttempts',
  'WRONG_PASSWORD': 'auth.errors.wrongPassword',
  'TWO_FACTOR_REQUIRED': 'auth.errors.twoFactorRequired',
  'TWO_FACTOR_ALREADY_ENABLED': 'auth.errors.twoFactorAlreadyEnabled',
  'TWO_FACTOR_NOT_ENABLED': 'auth.errors.twoFactorNotEnabled',
  'TWO_FACTOR_LOCKED': 'auth.errors.twoFactorLocked',
  'INVALID_TWO_FACTOR_CODE': 'auth.errors.twoFactorInvalidCode',
  'GOOGLE_NOT_CONFIGURED': 'auth.errors.googleNotConfigured',
  'INVALID_GOOGLE_TOKEN': 'auth.errors.googleLoginInvalid',
  'ACCOUNT_DISABLED': 'auth.errors.accountDisabled',
  'ADMIN_SELF_LOCKOUT': 'auth.errors.adminSelfLockout',
  'LAST_ADMIN_REQUIRED': 'auth.errors.lastAdminRequired',
  'VALIDATION_ERROR': 'auth.errors.invalidValue',
  'UNAUTHORIZED': 'auth.errors.authRequired',
  'EMAIL_ALREADY_EXISTS': 'auth.errors.emailAlreadyExists',
  'TOKEN_EXPIRED': 'auth.errors.tokenExpired',
  'TOKEN_INVALID': 'auth.errors.tokenInvalid',
  'TOKEN_REVOKED': 'auth.errors.tokenRevoked',
  'FORBIDDEN': 'auth.errors.forbidden',
  'NOT_FOUND': 'auth.errors.notFound',
  'SERVER_ERROR': 'auth.errors.serverError',
  'UNKNOWN_ERROR': 'auth.errors.unknownError'
};

export function serverErrorMessageKey(code: string): string {
  return SERVER_ERROR_MESSAGE_CODES[code.toUpperCase()] || 'auth.errors.unknownError';
}

export function translateServerErrorMessage(code: string, transloco: TranslocoService): string  {
  return transloco.translate(serverErrorMessageKey(code));
}