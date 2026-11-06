import { Injectable, inject } from '@angular/core';
import { Params, Router, UrlTree } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { RETURN_URL_PARAM, safeReturnUrl } from '@/core/utils/url.utils';

interface LoginRedirectParams {
  [RETURN_URL_PARAM]: string;
}

@Injectable({ providedIn: 'root' })
export class NavigationService {
  private readonly router = inject(Router);

  to(route: string, queryParams?: Params): UrlTree {
    return this.router.createUrlTree([route], { queryParams });
  }

  toLogin(returnUrl?: string): UrlTree {
    const queryParams: LoginRedirectParams | undefined = returnUrl ? { returnUrl } : undefined;
    return this.to(APP_ROUTES.login, queryParams);
  }

  toSessionCheck(returnUrl: string): UrlTree {
    const queryParams: LoginRedirectParams = { returnUrl };
    return this.to(APP_ROUTES.sessionCheck, queryParams);
  }

  toReturnUrl(returnUrl: string): UrlTree {
    return this.router.parseUrl(safeReturnUrl(returnUrl));
  }

  // Moving the user from pages and components
  goToLogin(returnUrl?: string): Promise<boolean> {
    return this.router.navigateByUrl(this.toLogin(returnUrl));
  }

  goHome(): Promise<boolean> {
    return this.router.navigateByUrl(this.to(APP_ROUTES.home));
  }

  goToLoginWithEmail(email: string): Promise<boolean> {
    return this.router.navigateByUrl(this.toLogin(), { state: { email } });
  }

  continueAfterAuth(): Promise<boolean> {
    return this.router.navigateByUrl(this.toReturnUrl(this.readReturnUrl()), { replaceUrl: true });
  }

  continueTo(returnUrl: string): Promise<boolean> {
    return this.router.navigateByUrl(this.toReturnUrl(returnUrl));
  }

  // Reading the destination
  readReturnUrl(): string {
    const raw = this.router.parseUrl(this.router.url).queryParams[RETURN_URL_PARAM];
    return safeReturnUrl(typeof raw === 'string' ? raw : null);
  }
}
