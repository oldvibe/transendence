
import { HttpInterceptorFn } from '@angular/common/http';
import { AuthService } from '../auth/auth.service';
import { inject } from '@angular/core';
import { API_CONFIG } from '@/core/api/api.config';
import { HttpErrorResponse } from '@angular/common/http';
import { catchError, switchMap, throwError } from 'rxjs';
import { CSRF_HEADER_NAME } from '../auth/auth.models';
import { readBackendError } from '../auth/auth.utils';
import { CsrfService } from '../auth/csrf.service';

const isUnauthorized = (error: unknown): error is HttpErrorResponse => error instanceof HttpErrorResponse && error.status === 401;

const isApiRequest = (url: string) => API_CONFIG.isApiEndpoint(url);

/** The session is still valid: an account form was submitted with the wrong current password. */
const isWrongPassword = (error: HttpErrorResponse) => readBackendError(error)?.code === 'WRONG_PASSWORD';

const isLogoutRequest = (url: string) => API_CONFIG.matchesApiRoute(url, API_CONFIG.AUTH.LOGOUT);

const isProtectedEndpoint = (url: string) => !API_CONFIG.isPublicEndpoint(url);

const SAFE_METHODS = ['GET', 'HEAD', 'OPTIONS', 'TRACE'];

export const crsfHeaderInterceptor: HttpInterceptorFn = (req, next) => {
  const csrfService = inject(CsrfService);

  if (SAFE_METHODS.includes(req.method) || !isApiRequest(req.url)) {
    return next(req);
  }

  return csrfService.getCsrfToken()
  .pipe(switchMap(token => (next(req.clone({ setHeaders: { [CSRF_HEADER_NAME]: token }})))))
};

export const authErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  return next(req).pipe(
    catchError((error: unknown) => {

      if (!isApiRequest(req.url)) {
        return throwError(() => error);
      }

      if (!isUnauthorized(error)) {
        return throwError(() => error);
      }
      
      if (isLogoutRequest(req.url)) {
        return throwError(() => error);
      }

      if (isWrongPassword(error) || !isProtectedEndpoint(req.url)) {
        return throwError(() => error);
      }
      auth.clearSession('SESSION_EXPIRED');
      return throwError(() => error);
    }),
  );
}
