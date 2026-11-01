/* something about authentication is happening here */

import { Injectable, inject, computed } from '@angular/core';
import { catchError, Observable, tap, throwError, map, BehaviorSubject } from 'rxjs';
import { finalize, shareReplay } from 'rxjs/operators';
import { HttpClient } from '@angular/common/http';
import { LoginRequest, RegisterRequest, RegisterResponse, TokenResponse, User } from './auth.models';
import { API_CONFIG } from '../api/api.config';

import { signal } from '@angular/core';
import { NotificationService } from '../services/notification.service';


/*
// Deferred features to consider for future improvements:

1. What the user sees when a session dies (the banner, the observer of session state, the marker on errors). This should wait for the first protected screen, so the design comes from real behavior.
2. Concurrent refreshes. It only matters if refresh tokens rotate, so ask the backend. If they do, it becomes a required fix and not an optimization.
3. Per-caller opt-out. Add it if startup or another screen turns out to need it.
4. A distinct backend error code for expired versus invalid tokens. Optional contract improvement.

*/

type AuthState = 'initializing' | 'authenticated' | 'unauthenticated';

const ACCESS_TOKEN_KEY = 'accessToken';
const REFRESH_TOKEN_KEY = 'refreshToken';
@Injectable({
    providedIn: 'root'
})

export class AuthService {
    

    private readonly _currentUser = signal<User | null>(null);
    readonly currentUser = this._currentUser.asReadonly();
    readonly isAuthenticated = computed(() => this.currentUser() !== null);
    readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');


    private refreshState: Observable<string> | null = null;
    /*
    The refreshState observable is used to track the state of the token refresh process.
    It is set to a new observable when a refresh is in progress, and reset to null when the refresh completes or fails.
    This allows other parts of the application to subscribe to the refreshState observable and react accordingly.

    null: no refresh in progress
    Observable<string>: a refresh is in progress, and the observable will emit the new access token when the refresh completes successfully.
    */
    
    private readonly stateSubject = new BehaviorSubject<AuthState>('initializing');
    readonly authState$ = this.stateSubject.asObservable();

    private accessToken: string | null = null;

    private http = inject(HttpClient);

    private updateTokens(accessToken: string, refreshToken: string): void {
        this.setAccessToken(accessToken);
        this.setRefreshToken(refreshToken);
    }
    
    getAccessToken(): string | null {
        if (this.accessToken === null) {
            this.accessToken = localStorage.getItem(ACCESS_TOKEN_KEY);
        }
        return this.accessToken;
    }

    setAccessToken(token: string | null): void {
        this.accessToken = token;
        if (token) {
            localStorage.setItem(ACCESS_TOKEN_KEY, token);
        } else {
            localStorage.removeItem(ACCESS_TOKEN_KEY);
        }
    }

    readonly getRefreshToken = (): string | null => localStorage.getItem(REFRESH_TOKEN_KEY);

    setRefreshToken(token: string | null): void {
        if (token) {
            localStorage.setItem(REFRESH_TOKEN_KEY, token);
        } else {
            localStorage.removeItem(REFRESH_TOKEN_KEY);
        }
    }

    setCurrentUser(user: User | null): void {
        this.stateSubject.next(user ? 'authenticated' : 'unauthenticated');
        this._currentUser.set(user);
    }

    hasRole(role: string): boolean {
        return this.currentUser()?.role === role;
    }
    
    register(request: RegisterRequest): Observable<RegisterResponse> {
        return this.http.post<RegisterResponse>(API_CONFIG.AUTH.REGISTER, request);
    }

    login(request: LoginRequest): Observable<TokenResponse> {
        return this.http.post<TokenResponse>(API_CONFIG.AUTH.LOGIN, request)
        .pipe(
            tap((response: TokenResponse) => {
                this.updateTokens(response.accessToken, response.refreshToken);
            }),
        );
    }

    logout(): Observable<void> {
        return this.http.post<void>(API_CONFIG.AUTH.LOGOUT, {
            refreshToken: this.getRefreshToken()
        }).pipe(
            tap(() => {
                this.clearSession();
            }),
            catchError((error) => {
                this.clearSession();
                return throwError(() => error);
            })
        );
    }

    // TODO: fail the request if getRefreshToken() returns null.
    refresh(): Observable<string> {
        if (this.refreshState) {
            return this.refreshState;
        }

        if (!this.getRefreshToken()) {
            return throwError(() => new Error('No refresh token available'));
        }

        this.refreshState = this.http
        .post<TokenResponse>(API_CONFIG.AUTH.REFRESH, {
            refreshToken: this.getRefreshToken(),
        })
        .pipe(
            tap((response) =>
            this.updateTokens(response.accessToken, response.refreshToken)
        ),
            map((response) => response.accessToken),
            finalize(() => {
            this.refreshState = null;
        }),
        shareReplay(1)
        );

        return this.refreshState;
    }

    loadCurrentUser(): Observable<User> {
        return this.http.get<User>(API_CONFIG.USERS.ME);
    }
    
    private initialize(): void {
        this.accessToken = localStorage.getItem(ACCESS_TOKEN_KEY);
        this.stateSubject.next(this.accessToken ? 'initializing' : 'unauthenticated');
        if (this.stateSubject.value !== 'initializing') {
            return;
        }
        if (this.accessToken) {
            this.loadCurrentUser().subscribe({
                next: (user) => {
                    this.stateSubject.next('authenticated');
                    this.setCurrentUser(user);
                },
                error: (error) => {
                    if (error.status === 401 && error.code === 'UNAUTHORIZED') {
                        this.clearSession();
                        return;
                    }
                    // The only case the user is not authenitcated is when the tokens are invalid
                    // Other cases like a network error shouldn't log the user out.
                }
            });
        }
    }

    clearSession(): void {
        if (this.stateSubject.value === 'unauthenticated') {
            return;
        }
        this.stateSubject.next('unauthenticated');
        this.setAccessToken(null);
        this.setRefreshToken(null);
        this.setCurrentUser(null);
    }

    constructor() {
        this.initialize();
    }
}
