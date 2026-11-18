// Auth Service Interceptor

import { HttpInterceptorFn } from '@angular/common/http';
import { AuthService } from '../auth/auth.service';
import { inject } from '@angular/core';
import { API_CONFIG } from '@/core/api/api.config';
import { HttpErrorResponse } from '@angular/common/http';
import { catchError, throwError, switchMap } from 'rxjs';
import { TokenStorage } from '../services/token-storage.service';

/*
    error class
    classes: {
        external: {
            token: no,
            recover-401: no
        },
        public: {
            token: no,
            recover-401: no
        },
        crendentials: {
            examples: [register, login]
            token: no,
            recover-401: no
            reason: (401 means wrong crendentials, handled by form)
        },
        refresh: {
            token: no,
            why?: (token travels as payload)
            recover-401: no
        },
        logout: {
            token: yes,
            recover-401: no
        },
        protected: {
            examples: ['/users/me'],
            token: yes,
            recover-401: yes
        }
    }

*/

const isUnauthorized = (error: unknown): error is HttpErrorResponse => error instanceof HttpErrorResponse && error.status === 401;

const isApiRequest = (url: string) => API_CONFIG.isApiEndpoint(url);

const isLogoutRequest = (url: string) => API_CONFIG.matchesApiRoute(url, API_CONFIG.AUTH.LOGOUT);

const isRefreshRequest = (url: string) => API_CONFIG.matchesApiRoute(url, API_CONFIG.AUTH.REFRESH);

const isProtectedEndpoint = (url: string, method: string) => {
    const isPublic = API_CONFIG.isPublicEndpoint(url);
    return !isPublic || (isPublic && method !== 'GET');
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
    
  if (API_CONFIG.isPublicEndpoint(req.url) || !isApiRequest(req.url)) {
    return next(req);
  }

  const accessToken = inject(TokenStorage).getAccessToken();
  if (accessToken) {
    const authReq = req.clone({
        setHeaders: {
            Authorization: `Bearer ${accessToken}`,
        },
    });
    return next(authReq);
  }

  return next(req);
};

export const authErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const tokenStorage = inject(TokenStorage);

  // save old access token to compare with ....
  const oldAccessToken = tokenStorage.getAccessToken();

  return next(req).pipe(
    catchError((error: unknown) => {

      // console.log(req.url, req.method, 'intercepted error', error);
      // [1] NOT OUR API (maps, fonts, CDN): never our business.
      if (!isApiRequest(req.url)) {
        // console.log('Least unexpected case');
        return throwError(() => error);
      }
      // console.log('is an api request');

      // [2] NOT A 401 (400 validation, 403, 404, 409, 5xx, status 0 / offline):
      //     the meaning depends on the caller, so it gets the error untouched.
      if (!isUnauthorized(error)) {
        return throwError(() => error);
      }
      // console.log('is a 401 error');

      // [2a] TOKEN CHANGED (another request refreshed the token while this
      // request was in flight). The caller gets the 401, because it was made
      // with the old token.
      if (tokenStorage.getAccessToken() !== oldAccessToken) {
        return next(req);
      }

      // console.log('token has not changed, trying to recover from 401');

      // [3] REFRESH REJECTED (this runs for the refresh call itself, which
      //     passes through this interceptor like any other request).
      //     A 401 here proves the refresh token is invalid or expired:
      //     the session is dead, so clear it. Any other refresh failure
      //     (timeout, 5xx) never reaches this line, so the session is
      //     left intact: "unknown" is not "dead".
      if (isRefreshRequest(req.url)) {
        
        auth.clearSession('session-expired');
        return throwError(() => error);
      }
      // console.log('is not a refresh request, session is still alive');

      // [4] LOGOUT: AuthService owns clearing the local session,
      //     whatever the server answers. Recovering here makes no sense.
      if (isLogoutRequest(req.url)) {
        return throwError(() => error);
      }

      // console.log('is not a logout request, session is still alive');
      // [5] NO RECOVERY APPLIES: public GETs, register, login.
      //     A 401 on login means wrong credentials: it belongs to the form.
      if (!isProtectedEndpoint(req.url, req.method)) {
        return throwError(() => error);
      }

      // console.log('Not a public endpoint, protected endpoint, trying to recover from 401');
      // [6] NO SESSION TO RECOVER (anonymous user reached a protected
      //     endpoint). Nothing to refresh, and no state change because
      //     no session ended. The caller gets the 401.
      if (!tokenStorage.getRefreshToken()) {
        return throwError(() => error);
      }
    
      // console.log('Session is alive, trying to recover from 401 by refreshing the token');
      // [7] RECOVER: refresh, then replay once.
      return auth.refresh().pipe(
        // [7a] Refresh failed: the caller gets the ORIGINAL 401 (the answer
        //      to the request it made), not the refresh endpoint's error.
        //      If the refresh was rejected, [3] already cleared the session.
        catchError(() => throwError(() => {
          // console.log('Refresh failed, returning original 401 error to caller');
          return error;
        })),

        // [7b] Refresh worked: replay through the chain, so authInterceptor
        //      reads the NEW token. No catchError here: a failed replay is
        //      forwarded as it is, and it can't loop back into this
        //      interceptor, which guarantees at most one retry.
        switchMap(() => next(req)),
      );
    }),
  );
};
