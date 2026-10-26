/* something about authentication is happening here */

import { Injectable, inject, computed } from '@angular/core';
import { Observable } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { LoginRequest, RegisterRequest, RegisterResponse, TokenResponse, User } from './auth.models';
import { API_ENDPOINTS } from '../api/api.config';

import { signal } from '@angular/core';

@Injectable({
    providedIn: 'root'
})

export class AuthService {
    
    private readonly _currentUser = signal<User | null>(null);
    readonly currentUser = this._currentUser.asReadonly();
    readonly isAuthenticated = computed(() => this.currentUser() !== null);
    readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

    private accessToken: string | null = null;

    private http = inject(HttpClient);

    getAccessToken(): string | null {
        return this.accessToken;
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

    loadCurrentUser(): Observable<User> {
        return this.http.get<User>(API_ENDPOINTS.AUTH.CURRENT_USER);
    }
}
