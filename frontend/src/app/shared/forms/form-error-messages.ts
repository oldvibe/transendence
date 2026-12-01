import type { TranslocoService } from '@jsverse/transloco';

const accountEmail = {
  required: 'account.errors.emailRequired',
  email: 'account.errors.emailInvalid',
  notBlank: 'account.errors.emailBlank',
  notWhitespace: 'account.errors.emailWhitespace'
};

const accountPassword = {
  required: 'account.errors.passwordRequired',
  notBlank: 'account.errors.passwordBlank'
};

export const FORM_ERROR_MESSAGE_KEYS = {
  login: {
    email: {
      required: 'auth.login.errors.emailRequired',
      email: 'auth.login.errors.emailInvalid'
    },
    password: {
      required: 'auth.login.errors.passwordRequired',
      notBlank: 'auth.login.errors.passwordBlank'
    }
  },
  register: {
    email: {
      required: 'auth.register.errors.emailRequired',
      email: 'auth.register.errors.emailInvalid'
    },
    username: {
      required: 'auth.register.errors.usernameRequired',
      notBlank: 'auth.register.errors.usernameBlank',
      minlength: 'auth.register.errors.usernameLength'
    },
    password: {
      required: 'auth.register.password.required',
      minlength: 'auth.register.password.minLength',
      notBlank: 'auth.register.errors.passwordBlank'
    },
    terms: {
      required: 'auth.register.errors.termsAccepted'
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
