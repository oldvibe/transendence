
import { HttpInterceptorFn } from '@angular/common/http';
import { AuthService } from '../auth/auth.service';
import { inject } from '@angular/core';
import { API_CONFIG } from '@/core/api/api.config';
import { HttpErrorResponse } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { REASONS } from '../utils/url.utils';

const isUnauthorized = (error: unknown): error is HttpErrorResponse => error instanceof HttpErrorResponse && error.status === 401;

const isApiRequest = (url: string) => API_CONFIG.isApiEndpoint(url);

const isLogoutRequest = (url: string) => API_CONFIG.matchesApiRoute(url, API_CONFIG.AUTH.LOGOUT);

const isProtectedEndpoint = (url: string) => !API_CONFIG.isPublicEndpoint(url);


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

      if (!isProtectedEndpoint(req.url)) {
        return throwError(() => error);
      }
      auth.clearSession(REASONS.SESSION_EXPIRED);
      return throwError(() => error);
    }),
  );
}
