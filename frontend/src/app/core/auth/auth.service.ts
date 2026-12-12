/* something about authentication is happening here */

import { Injectable, inject, computed } from '@angular/core';
import { Observable, tap, throwError, map, BehaviorSubject, timer } from 'rxjs';
import { finalize, shareReplay, filter, take, switchMap } from 'rxjs/operators';
import { Subscription } from 'rxjs';
import { toSignal } from '@angular/core/rxjs-interop';
import { HttpClient } from '@angular/common/http';
import {
    CrsfTokenResponse,
    LoginRequest,
    AuthResponse,
    GoogleLoginRequest,
    RegisterRequest,
    TwoFactorCodeRequest,
    TwoFactorDisableRequest,
    TwoFactorEnableResponse,
    TwoFactorSetupResponse,
    User,
    CSRF_HEADER_NAME,
} from './auth.models';

import { API_CONFIG } from '../api/api.config';
import { signal } from '@angular/core';
import { ApiClient } from '../api/client/api-client.service';

const AUTH_ENDPOINTS = {
  CSRF: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.CSRF}`,
  REGISTER: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.REGISTER}`,
  LOGIN: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.LOGIN}`,
  GOOGLE: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.GOOGLE}`,
  TWO_FACTOR_SETUP: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.TWO_FACTOR_SETUP}`,
  TWO_FACTOR_ENABLE: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.TWO_FACTOR_ENABLE}`,
  TWO_FACTOR_DISABLE: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.TWO_FACTOR_DISABLE}`,
  LOGOUT: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.LOGOUT}`,
  REFRESH: `${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.REFRESH}`,
  USERS: {
      ME: `${API_CONFIG.BASE_URL}${API_CONFIG.USERS.ME}`,
      AVATAR: `${API_CONFIG.BASE_URL}${API_CONFIG.USERS.AVATAR}`,
  }
}   

export type AuthState = 'initializing' | 'authenticated' | 'unauthenticated' | 'unverified';

@Injectable({
    providedIn: 'root'
})
export class AuthService {

  private readonly _currentUser = signal<User | null>(null);
  readonly currentUser = this._currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this.currentUser() !== null);
  readonly isAdmin = computed(() => this.currentUser()?.roles.includes('ADMIN') ?? false);
  private refreshState: Observable<string> | null = null;
  private readonly api = inject(ApiClient);

  private readonly stateSubject = new BehaviorSubject<AuthState>('initializing');
  readonly authState$ = this.stateSubject.asObservable();
  readonly authState = toSignal(this.authState$, { requireSync: true });
  private http = inject(HttpClient);
  private logoutReason: string | null = null;
  private loading = false;
  private loadingSub: Subscription | null = null;

  readLogoutReason() {
    return this.logoutReason;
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
        return this.currentUser()?.roles.includes(role as import('./auth.models').Role) ?? false;
    }

    register(request: RegisterRequest): Observable<RegisterRequest> {
      return this.getCsrfToken().pipe(
        switchMap(response => {
          return this.http.post<RegisterRequest>(AUTH_ENDPOINTS.REGISTER, request, {
            headers: {
              [CSRF_HEADER_NAME]: response.token
            }
          });
        })
      )
    }

    login(request: LoginRequest): Observable<AuthResponse> {
      this.cancelInFlightRequests();
      return this.http.post<AuthResponse>(AUTH_ENDPOINTS.LOGIN, request);
    }

    googleLogin(request: GoogleLoginRequest): Observable<AuthResponse> {
      this.cancelInFlightRequests();
      return this.http.post<AuthResponse>(AUTH_ENDPOINTS.GOOGLE, request);
    }

    setupTwoFactor(): Observable<TwoFactorSetupResponse> {
      return this.api.post<TwoFactorSetupResponse>(AUTH_ENDPOINTS.TWO_FACTOR_SETUP, null);
    }

    enableTwoFactor(request: TwoFactorCodeRequest): Observable<TwoFactorEnableResponse> {
      return this.api.post<TwoFactorEnableResponse>(AUTH_ENDPOINTS.TWO_FACTOR_ENABLE, request);
    }

    disableTwoFactor(request: TwoFactorDisableRequest): Observable<void> {
      return this.api.post<void>(AUTH_ENDPOINTS.TWO_FACTOR_DISABLE, request);
    }

    logout(): void {
      this.http.post<void>(AUTH_ENDPOINTS.LOGOUT, {}).subscribe({
        next: () => {
          this.clearSession();
        },
        error: (_) => {
          this.clearSession();
        },
        
      });
    }

    refresh(): Observable<string> {
      return new Observable<string>().pipe(map(() => ''));
    }

    // public api
    getUser(): Observable<User> {
      return this.http.get<User>(AUTH_ENDPOINTS.USERS.ME);
    }
    
    patchUser(request: Pick<User, 'displayName'> & Partial<Pick<User, 'image'>>): Observable<User> {
      return this.http.patch<User>(AUTH_ENDPOINTS.USERS.ME, request);
    }

    uploadCurrentUserAvatar(file: File): Observable<void> {
      const body = new FormData();
      body.append('file', file);
      return this.http.post<void>(AUTH_ENDPOINTS.USERS.AVATAR, body);
    }

    removeCurrentUserAvatar(): Observable<void> {
      return this.http.delete<void>(AUTH_ENDPOINTS.USERS.AVATAR);
    }

    loadCurrentUser(): Observable<User> {
      return this.getUser().pipe(
        tap((user) => this.setCurrentUser(user)),
      );
    }

    private getCsrfToken(): Observable<CrsfTokenResponse> {
      return this.http.get<CrsfTokenResponse>(`${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.CSRF}`);
    }

    deleteUser(): Observable<void> {
      return this.http.delete<void>(AUTH_ENDPOINTS.USERS.ME);
    }

    updateCurrentUser(request: Pick<User, 'displayName' | 'email' | 'image'>): Observable<User> {
      return this.http.patch<User>(AUTH_ENDPOINTS.USERS.ME, request);
    }
    
    // runs at startup
    private startupLoad(): Subscription | null {
        if (this.loading) {
            return null;
        }
        
        console.log('AuthService: startupLoad() called');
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
      this.cancelInFlightRequests();
      this.setAuthState('unauthenticated', logoutReason);
      this.setCurrentUser(null);
    }

    init(): void {
      this.setAuthState('initializing');
      this.getUser().subscribe({
        next: (user) => this.setCurrentUser(user),
        error: (error) => {
          if (error.status === 401) {
            this.clearSession('session-expired');
            return;
          }
          this.setAuthState('unverified');
        },
      });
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
