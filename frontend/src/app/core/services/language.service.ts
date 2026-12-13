// Language Service 

import { computed, effect, inject, Injectable, signal } from '@angular/core';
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

@Injectable({ providedIn: 'root' })
export class LanguageService {
private readonly transloco = inject<TranslocoService>(TranslocoService);

  readonly languages: readonly Language[] = [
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
      document.documentElement.lang = code;
      localStorage.setItem(STORAGE_KEY, code);

      firstValueFrom(this.transloco.load(code)).then(() => {
        if (this.locale() === code) {
          this.transloco.setActiveLang(code);
        }
      });
    });
    
    effect(() => {
      const dir = this.dir();
      document.documentElement.dir = dir;
      localStorage.setItem(DIRECTION_STORAGE_KEY, this.directionPreference());
    });
  }

  setLocale(locale: LanguageCode) {
    if (locale !== this.locale()) {
      this.directionPreference.set('auto');
    }
    this.locale.set(locale);
    localStorage.setItem(STORAGE_KEY, locale);
  }

  setDirection(preference: DirectionPreference): void {
    this.directionPreference.set(preference);
    localStorage.setItem(DIRECTION_STORAGE_KEY, preference);
  }

  private readSavedLocale(): LanguageCode {
    const saved = localStorage.getItem(STORAGE_KEY) as LanguageCode | null;
    if (saved && this.languages.some(lang => lang.code === saved)) {
      return saved;
    }
    return 'en';
  }

  private readSavedDirection(): DirectionPreference {
    const saved = localStorage.getItem(DIRECTION_STORAGE_KEY);
    if (saved === 'ltr' || saved === 'rtl') {
      return saved;
    }
    return 'auto';
  }
}