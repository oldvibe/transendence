
export const RETURN_URL_PARAM = 'returnUrl';

export function safeReturnUrl(returnUrl: string | null): string {

  if (!returnUrl || !returnUrl.startsWith('/') || returnUrl.startsWith('//')) {
    return '/'
  }

  return returnUrl;
}
