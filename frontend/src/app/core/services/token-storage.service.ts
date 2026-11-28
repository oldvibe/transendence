// core/auth/token-storage.ts
import { Injectable } from '@angular/core';
import { distinctUntilChanged, filter, fromEvent, map } from 'rxjs';

const TOKEN_STORAGE_KEY = 'tokenStorage';

// The shape stored under TOKEN_STORAGE_KEY. Its property names ARE the field names.
interface StoredTokens {
  accessToken: string;
  refreshToken: string;
}

@Injectable({ providedIn: 'root' })
export class TokenStorage {
  getAccessToken(): string | null {
    return this.readTokens()?.accessToken ?? null;
  }

  getRefreshToken(): string | null {
    return this.readTokens()?.refreshToken ?? null;
  }

  set(accessToken: string, refreshToken: string): void {
    const tokens: StoredTokens = { accessToken, refreshToken };
    try {
      localStorage.setItem(TOKEN_STORAGE_KEY, JSON.stringify(tokens));
    } catch {
      // storage blocked or full: the session simply won't persist
    }
  }

  clear(): void {
    try {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    } catch {}
  }

  // fires only for changes made by OTHER tabs
  readonly changes$ = fromEvent<StorageEvent>(window, 'storage').pipe(
    filter((e) => e.key === null || e.key === TOKEN_STORAGE_KEY),
    map(() => (this.getRefreshToken() ? 'set' : 'cleared') as 'set' | 'cleared'),
    distinctUntilChanged()
  );

  private readTokens(): StoredTokens | null {
    try {
      const raw = localStorage.getItem(TOKEN_STORAGE_KEY);
      if (!raw) return null;

      const parsed: Partial<StoredTokens> | null = JSON.parse(raw);
      if (
        typeof parsed?.accessToken === 'string' && parsed.accessToken &&
        typeof parsed?.refreshToken === 'string' && parsed.refreshToken
      ) {
        return { accessToken: parsed.accessToken, refreshToken: parsed.refreshToken };
      }
      return null; // missing or malformed fields: behave as "no token"
    } catch {
      return null; // storage unavailable or invalid JSON: behave as "no token"
    }
  }
}