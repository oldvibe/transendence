/* something about authentication is happening here */

import { Injectable, inject, computed } from '@angular/core';
import { Observable } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { LoginRequest, RegisterRequest, RegisterResponse, TokenResponse, User } from './auth.models';
import { API_ENDPOINTS } from '../api/api.config';

import { signal } from '@angular/core';


type AuthState = 'initializing' | 'authenticated' | 'unauthenticated';

@Injectable({
    providedIn: 'root'
})

export class AuthService {
    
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
            this.accessToken = localStorage.getItem('accessToken');
        }
        return this.accessToken;
    }

    setAccessToken(token: string | null): void {
        this.accessToken = token;
        if (token) {
            localStorage.setItem('accessToken', token);
        } else {
            localStorage.removeItem('accessToken');
        }
    }


    readonly getRefreshToken = (): string | null => localStorage.getItem('refreshToken');

    setRefreshToken(token: string | null): void {
        if (token) {
            localStorage.setItem('refreshToken', token);
        } else {
            localStorage.removeItem('refreshToken');
        }
    }

    setCurrentUser(user: User | null): void {
        this._currentUser.set(user);
    }

    hasRole(role: string): boolean {
        return this.currentUser()?.role === role;
    }
    
    register(request: RegisterRequest): Observable<RegisterResponse> {
        return this.http.post<RegisterResponse>(API_ENDPOINTS.AUTH.REGISTER, request);
    }

    login(request: LoginRequest): Observable<TokenResponse> {
        return this.http.post<TokenResponse>(API_ENDPOINTS.AUTH.LOGIN, request);
    }

    logout(): Observable<void> {
        return this.http.post<void>(API_ENDPOINTS.AUTH.LOGOUT, {});
    }

    refresh(): Observable<TokenResponse> {
        return this.http.post<TokenResponse>(API_ENDPOINTS.AUTH.REFRESH, {});
    }

    loadCurrentUser(): Observable<User> {
        return this.http.get<User>(API_ENDPOINTS.USERS.ME);
    }
    
    private initialize(): void {
        this.state = 'initializing';
        this.accessToken = localStorage.getItem('accessToken');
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
