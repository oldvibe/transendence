// core/auth/token-storage.ts
import { Injectable } from '@angular/core';
import { distinctUntilChanged, filter, fromEvent, map } from 'rxjs';

const ACCESS_KEY = 'accessToken';     // use your real key names
const REFRESH_KEY = 'refreshToken';

@Injectable({ providedIn: 'root' })
export class TokenStorage {
  getAccessToken(): string | null {
    return this.read(ACCESS_KEY);
  }

  getRefreshToken(): string | null {
    return this.read(REFRESH_KEY);
  }

  set(accessToken: string, refreshToken: string): void {
    try {
      localStorage.setItem(ACCESS_KEY, accessToken);
      localStorage.setItem(REFRESH_KEY, refreshToken);
    } catch {
      // storage blocked or full: the session simply won't persist
    }
  }

  clear(): void {
    try {
      localStorage.removeItem(ACCESS_KEY);
      localStorage.removeItem(REFRESH_KEY);
    } catch {}
  }

  // fires only for changes made by OTHER tabs
  readonly changes$ = fromEvent<StorageEvent>(window, 'storage').pipe(
    filter((e) => e.key === null || e.key === ACCESS_KEY || e.key === REFRESH_KEY),
    map(() => (this.getRefreshToken() ? 'set' : 'cleared') as 'set' | 'cleared'),
    distinctUntilChanged()
  );

  private read(key: string): string | null {
    try {
      return localStorage.getItem(key) || null;
    } catch {
      return null;   // storage unavailable: behave as "no token"
    }
  }
}