
export const RETURN_URL_PARAM = 'returnUrl';
export const REASON_PARAM = 'reason';

export const REASONS = {
  AUTH_REQUIRED: 'AUTH_REQUIRED',
  SESSION_EXPIRED: 'SESSION_EXPIRED',
  $2FA_REQUIRED: '2FA_REQUIRED',
  SESSION_CHECK: 'SESSION_CHECK',
};

export function safeReturnUrl(returnUrl: string | null): string {

  if (!returnUrl || !returnUrl.startsWith('/') || returnUrl.startsWith('//')) {
    return '/'
  }

  return returnUrl;
}
