// Auth Service Interceptor

import { HttpInterceptorFn } from '@angular/common/http';
import { AuthService } from '../auth/auth.service';
import { inject } from '@angular/core';
import { API_ENDPOINTS } from '@/core/api/api.config';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { NotificationService } from '../services/notification.service';
import { catchError, throwError, switchMap } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
    
    if (!API_ENDPOINTS.isProtectedEndpoint(req.url)) {
        return next(req);
    }

    const accessToken = inject(AuthService).getAccessToken();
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

const isAuthRequest = (url: string) => API_ENDPOINTS.isAuthEndpoint(url);
const isUnauthorized = (error: unknown): error is HttpErrorResponse => error instanceof HttpErrorResponse && error.status === 401;

export const authErrorInterceptor: HttpInterceptorFn = (req, next) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const notfifcation = inject(NotificationService);

    const endSession = () => {
        auth.clearSession();
        if (!router.url.startsWith('/login')) {
            notfifcation.error('Your session has expired. Please log in again.');
            router.navigate(['/login'], { queryParams: { returnUrl: router.url } });
        }
    }

    return next(req).pipe(
        catchError((error: unknown) => {
            // request is not 401 so forward the error
            if (!isUnauthorized(error)) {
                return throwError(() => error);
            }
            // 401 but it's auth, auth service will handle it, forward the error
            if (isAuthRequest(req.url)) {
                return throwError(() => error);
            }

            // No refresh token, end session
            if (!auth.getRefreshToken()) {
                endSession();
                return throwError(() => error);
            }

            return auth.refresh().pipe(
                catchError((refreshError: unknown) => {
                    endSession();
                    return throwError(() => refreshError);
                }),
                switchMap(() => next(req).pipe(
                    catchError((error: unknown) => {
                        if (isUnauthorized(error)) {
                            endSession();
                        }
                        return throwError(() => error);
                    }),
                )),
            );
        }),
    );
};