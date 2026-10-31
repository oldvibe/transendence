/* something about authentication is happening here */

import { Injectable, inject, computed } from '@angular/core';
import { catchError, Observable, tap, throwError } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { LoginRequest, RegisterRequest, RegisterResponse, TokenResponse, User } from './auth.models';
import { API_CONFIG } from '../api/api.config';

import { signal } from '@angular/core';


type AuthState = 'initializing' | 'authenticated' | 'unauthenticated';

@Injectable({
    providedIn: 'root'
})

export class AuthService {
    
    readonly ACCESS_TOKEN_KEY = 'accessToken';
    readonly REFRESH_TOKEN_KEY = 'refreshToken';

    private readonly _currentUser = signal<User | null>(null);
    readonly currentUser = this._currentUser.asReadonly();
    readonly isAuthenticated = computed(() => this.currentUser() !== null);
    readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

    private _state: AuthState = 'initializing';
    
    get state(): AuthState {
        return this._state;
    }

    set state(newState: AuthState) {
        this._state = newState;
    }

    private accessToken: string | null = null;

    private http = inject(HttpClient);

    getAccessToken(): string | null {
        if (this.accessToken === null) {
            this.accessToken = localStorage.getItem(this.ACCESS_TOKEN_KEY);
        }
        return this.accessToken;
    }

    setAccessToken(token: string | null): void {
        this.accessToken = token;
        if (token) {
            localStorage.setItem(this.ACCESS_TOKEN_KEY, token);
        } else {
            localStorage.removeItem(this.ACCESS_TOKEN_KEY);
        }
    }


    readonly getRefreshToken = (): string | null => localStorage.getItem(this.REFRESH_TOKEN_KEY);

    setRefreshToken(token: string | null): void {
        if (token) {
            localStorage.setItem(this.REFRESH_TOKEN_KEY, token);
        } else {
            localStorage.removeItem(this.REFRESH_TOKEN_KEY);
        }
    }

    setCurrentUser(user: User | null): void {
        this._currentUser.set(user);
    }

    hasRole(role: string): boolean {
        return this.currentUser()?.role === role;
    }
    
    register(request: RegisterRequest): Observable<RegisterResponse> {
        return this.http.post<RegisterResponse>(API_CONFIG.AUTH.REGISTER, request);
    }

    login(request: LoginRequest): Observable<TokenResponse> {
        return this.http.post<TokenResponse>(API_CONFIG.AUTH.LOGIN, request);
    }

    logout(): Observable<void> {
        return this.http.post<void>(API_CONFIG.AUTH.LOGOUT, {
            refreshToken: this.getRefreshToken()
        }).pipe(
            tap(() => {
                this.clearSession();
            })
        );
    }

    refresh(): Observable<TokenResponse> {
        return this.http.post<TokenResponse>(API_CONFIG.AUTH.REFRESH, {
            refreshToken: this.getRefreshToken()
        })
        .pipe(
            tap((response: TokenResponse) => {
                this.setAccessToken(response.accessToken);
                this.setRefreshToken(response.refreshToken);
            })
        );
    }

    loadCurrentUser(): Observable<User> {
        return this.http.get<User>(API_CONFIG.USERS.ME);
    }
    
    private initialize(): void {
        this.state = 'initializing';
        this.accessToken = localStorage.getItem(this.ACCESS_TOKEN_KEY);
        if (this.accessToken) {
            this.loadCurrentUser().subscribe({
                next: (user) => {
                    this.state = 'authenticated';
                    this.setCurrentUser(user);
                },
                error: (error) => {
                    console.error('Failed to load current user:', error);
                    this.clearSession();
                }
            });
        }
    }

    clearSession(): void {
        this.state = 'unauthenticated';
        this.setAccessToken(null);
        this.setRefreshToken(null);
        this.setCurrentUser(null);
    }

    constructor() {
        this.initialize();
    }
}
