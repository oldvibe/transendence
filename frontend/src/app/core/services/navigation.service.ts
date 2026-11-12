import { Injectable, inject } from '@angular/core';
import { Params, Router, UrlTree } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { RETURN_URL_PARAM, safeReturnUrl, REASON_PARAM } from '@/core/utils/url.utils';

interface LoginRedirectParams {
  [RETURN_URL_PARAM]?: string;
  [REASON_PARAM]?: string;
 
}

@Injectable({ providedIn: 'root' })

export class NavigationService {
  private readonly router = inject(Router);

  to(route: string, queryParams?: Params): UrlTree {
    return this.router.createUrlTree([route], { queryParams });
  }

  goto(route: string, queryParams?: Params): Promise<boolean> {
    return this.router.navigateByUrl(this.to(route, queryParams));
  }

  toLogin(params: LoginRedirectParams = {}): UrlTree {
    const queryParams: LoginRedirectParams | undefined = params.returnUrl ? { ...params } : undefined;
    return this.to(APP_ROUTES.login, queryParams);
  }

  toSessionCheck(returnUrl: string): UrlTree {
    const queryParams: Params = { returnUrl };
    return this.to(APP_ROUTES.sessionCheck, queryParams);
  }

  toReturnUrl(returnUrl: string): UrlTree {
    return this.router.parseUrl(safeReturnUrl(returnUrl));
  }

  // Moving the user from pages and components
  goToLogin(params: LoginRedirectParams): Promise<boolean> {
    return this.router.navigateByUrl(this.toLogin(params));
  }

  goHome(): Promise<boolean> {
    return this.router.navigateByUrl(this.to(APP_ROUTES.home));
  }

  goToLoginWithEmail(email: string): Promise<boolean> {
    return this.router.navigateByUrl(this.toLogin(), { state: { email } });
  }

  continueAfterAuth(): Promise<boolean> {
    return this.continueTo(this.readReturnUrl());
  }

  continueTo(returnUrl: string): Promise<boolean> {
    return this.router.navigateByUrl(this.toReturnUrl(returnUrl));
  }

  // Reading the destination
  readReturnUrl(): string {
    const raw = this.router.parseUrl(this.router.url).queryParams[RETURN_URL_PARAM];
    return safeReturnUrl(typeof raw === 'string' ? raw : null);
  }

  removeQureryParam(param: string): void {
    this.router.navigate([], {
      queryParams: { [param]: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }
}

