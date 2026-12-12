import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import {
  computed,
  effect,
  inject,
  Injectable,
  PLATFORM_ID,
  REQUEST,
  signal,
} from '@angular/core';

import { TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';

export type LanguageCode = 'en' | 'fr' | 'ar';
export type LanguageRegion = 'US' | 'FR' | 'MA';
export type DirectionPreference = 'auto' | 'ltr' | 'rtl';

export interface Language {
  code: LanguageCode;
  region: LanguageRegion;
  label: string;
  dir: 'ltr' | 'rtl';
}

const STORAGE_KEY = 'locale';
const DIRECTION_STORAGE_KEY = 'atlasmatch-direction';
const COOKIE_MAX_AGE_SECONDS = 60 * 60 * 24 * 365;

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly transloco = inject<TranslocoService>(TranslocoService);
  private readonly document = inject(DOCUMENT);
  private readonly request = inject(REQUEST, { optional: true });
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  private languages: readonly Language[] = [
    { code: 'en', region: 'US', label: 'English', dir: 'ltr' },
    { code: 'fr', region: 'FR', label: 'Français', dir: 'ltr' },
    { code: 'ar', region: 'MA', label: 'العربية', dir: 'rtl' },
  ];

  readonly locale = signal<LanguageCode>(this.readSavedLocale());
  readonly current = computed(() => this.languages.find(lang => lang.code === this.locale())!);
  readonly directionPreference = signal<DirectionPreference>(this.readSavedDirection());
  readonly dir = computed(() => {
    const preference = this.directionPreference();
    return preference === 'auto' ? this.current().dir : preference;
  });

  constructor() {
    effect(() => {
      const code = this.locale();
      this.document.documentElement.lang = code;
      this.writeCookie(STORAGE_KEY, code);

      void firstValueFrom(this.transloco.load(code)).then(() => {
        if (this.locale() === code) {
          this.transloco.setActiveLang(code);
        }
      });
    });

    effect(() => {
      this.document.documentElement.dir = this.dir();
      this.writeCookie(DIRECTION_STORAGE_KEY, this.directionPreference());
    });
  }

  setLocale(locale: LanguageCode): void {
    if (locale !== this.locale()) {
      this.directionPreference.set('auto');
    }
    this.locale.set(locale);
  }

  setDirection(preference: DirectionPreference): void {
    this.directionPreference.set(preference);
  }

  private readSavedLocale(): LanguageCode {
    const saved = this.readCookie(STORAGE_KEY);
    return this.languages.find(lang => lang.code === saved)?.code ?? 'en';
  }

  private readSavedDirection(): DirectionPreference {
    const saved = this.readCookie(DIRECTION_STORAGE_KEY);
    return saved === 'ltr' || saved === 'rtl' ? saved : 'auto';
  }

  private readCookie(name: string): string | null {
    const header = this.isBrowser
      ? this.document.cookie
      : (this.request?.headers.get('cookie') ?? '');
    for (const part of header.split(';')) {
      const [key, ...rest] = part.trim().split('=');
      if (key === name) {
        return decodeURIComponent(rest.join('='));
      }
    }
    return null;
  }

  private writeCookie(name: string, value: string): void {
    if (!this.isBrowser) {
      return;
    }
    this.document.cookie =
      `${name}=${encodeURIComponent(value)}; Path=/; Max-Age=${COOKIE_MAX_AGE_SECONDS}; SameSite=Lax`;
  }
}