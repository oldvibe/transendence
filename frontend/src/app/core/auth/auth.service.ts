/* something about authentication is happening here */

import { Injectable, inject, computed } from '@angular/core';
import { catchError, Observable, tap, throwError, map, BehaviorSubject, timer } from 'rxjs';
import { finalize, shareReplay, filter, take } from 'rxjs/operators';
import { Subscription } from 'rxjs';
import { toSignal } from '@angular/core/rxjs-interop';
import { HttpClient } from '@angular/common/http';
import { LoginRequest, RegisterRequest, RegisterResponse, TokenResponse, User } from './auth.models';
import { API_CONFIG } from '../api/api.config';
import { signal } from '@angular/core';

// import { NotificationService } from '@/core/services/notification.service';


/*
// Deferred features to consider for future improvements:

1. What the user sees when a session dies (the banner, the observer of session state, the marker on errors). This should wait for the first protected screen, so the design comes from real behavior.
2. Concurrent refreshes. It only matters if refresh tokens rotate, so ask the backend. If they do, it becomes a required fix and not an optimization.
3. Per-caller opt-out. Add it if startup or another screen turns out to need it.
4. A distinct backend error code for expired versus invalid tokens. Optional contract improvement.

*/

export type AuthState = 'initializing' | 'authenticated' | 'unauthenticated' | 'unverified';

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
    readonly authState = toSignal(this.authState$, { requireSync: true });
    private http = inject(HttpClient);
    private logoutReason: string | null = null;
    private loading = false;
    // 
    private loadingSub: Subscription | null = null;

    readLogoutReason() {
        return this.logoutReason;
    }

    private updateTokens(accessToken: string, refreshToken: string): void {
        this.setAccessToken(accessToken);
        this.setRefreshToken(refreshToken);
    }

    getAccessToken(): string | null {
        try {
            return localStorage.getItem(ACCESS_TOKEN_KEY);
        } catch (_) {
            return null;
        }
    }

    setAccessToken(token: string | null): void {
        try {
            localStorage.setItem(ACCESS_TOKEN_KEY, token ?? '');
        } catch (_) {}
    }

    getRefreshToken(): string | null {
        try {
            return localStorage.getItem(REFRESH_TOKEN_KEY);
        } catch (_) {
            return null;
        }
    }  

    setRefreshToken(token: string | null): void {
       try {
            localStorage.setItem(REFRESH_TOKEN_KEY, token ?? '');
        } catch (_) {}
    }

    setAuthState(state: AuthState, logoutReason: string | null = null): void {
        this.stateSubject.next(state);
        if (state === 'unauthenticated' && logoutReason) {
    
            this.logoutReason = logoutReason;
        }
    }

    setCurrentUser(user: User | null): void {
        this._currentUser.set(user);
        this.setAuthState(user ? 'authenticated' : 'unauthenticated');        
    }

    hasRole(role: string): boolean {
        return this.currentUser()?.role === role;
    }
    
    register(request: RegisterRequest): Observable<RegisterResponse> {
        return this.http.post<RegisterResponse>(API_CONFIG.AUTH.REGISTER, request);
    }

    login(request: LoginRequest): Observable<TokenResponse> {
        
        this.cancelInFlightRequests();
        return this.http.post<TokenResponse>(API_CONFIG.AUTH.LOGIN, request)
        .pipe(
            tap((response: TokenResponse) => {
                this.updateTokens(response.accessToken, response.refreshToken);
            }),
        );
    }

    // logout to the user always succeeds
    logout(): void {
        const refreshToken = this.getRefreshToken();
        if (refreshToken) {
            this.http.post(API_CONFIG.AUTH.LOGOUT, { refreshToken }).subscribe({
               
                error: (error) => {
                    console.error('Logout failed', error);
                }
            });
        }

        this.clearSession();
    }

    refresh(): Observable<string> {
        if (this.refreshState) {
            return this.refreshState;
        }

        if (!this.getRefreshToken()) {
            return throwError(() => new Error('No refresh token available'));
        }

        const usedRefreshToken = this.getRefreshToken();
        this.refreshState = this.http
        .post<TokenResponse>(API_CONFIG.AUTH.REFRESH, {
            refreshToken: this.getRefreshToken(),
        })
        .pipe(
            tap((response) => {
                if (usedRefreshToken !== this.getRefreshToken()) {
                    throw new Error('Refresh token changed during refresh process');
                }
                this.updateTokens(response.accessToken, response.refreshToken)
            }
        ),
        map((response) => response.accessToken),
        finalize(() => {
            this.refreshState = null;
        }),
        shareReplay(1)
        );

        return this.refreshState;
    }

    // public api
    getUser(): Observable<User> {
        return this.http.get<User>(API_CONFIG.USERS.ME);
    }
    
    // runs at startup
    private startupLoad(): Subscription | null {
        if (this.loading) {
            return null;
        }
        
        this.loading = true;
        this.loadingSub = this.getUser()
        .pipe(finalize(() => { this.loading = false; }))
        .subscribe({
            next: (user) => this.setCurrentUser(user),
            error: (error) => {
                if (error.status === 401) {
                    this.clearSession('session-expired');
                    return;
                }
                this.setAuthState('unverified');
            },
        });
        return this.loadingSub;
    }

    clearSession(logoutReason: string | null = null) {
        console.log('Clearing session, reason:', logoutReason);
        this.cancelInFlightRequests();
        this.setAuthState('unauthenticated', logoutReason);
        this.setAccessToken(null);
        this.setRefreshToken(null);
        this.setCurrentUser(null);
    }

    init(): void {
        this.setAuthState(this.getAccessToken() ? 'initializing' : 'unauthenticated');
        if (this.stateSubject.value !== 'initializing') {
            return;
        }

        const timeout = timer(5000).subscribe(() => {
            if (this.stateSubject.value === 'initializing') {
                this.stateSubject.next('unverified');
            }
        });

        this.startupLoad()?.add(() => {timeout.unsubscribe()});
    }

    readonly ready$ = this.authState$.pipe(
        filter((state: AuthState) => state !== 'initializing'),
        take(1),
    );

    retryLoad(): void {
        if (this.stateSubject.value !== 'unverified') {
            return;
        }

        this.startupLoad();
    }

    private cancelInFlightRequests(): void {
        this.loadingSub?.unsubscribe();
        this.loadingSub = null;
    }
   
}
