
import { Router, UrlTree } from '@angular/router';

export const RETURN_URL_PARAM = 'returnUrl';

export function safeReturnUrl(returnUrl: string | null, router: Router): UrlTree {

  if (!returnUrl || !returnUrl.startsWith('/') || returnUrl.startsWith('//')) {
    return router.createUrlTree(['/']);
  }

  try {
    const parsedUrl = new URL(returnUrl, window.location.origin);
    if (parsedUrl.origin !== window.location.origin) {
      return router.createUrlTree(['/']);
    }

    return router.parseUrl(returnUrl);
  } catch {
    return router.createUrlTree(['/']);
  }
}
