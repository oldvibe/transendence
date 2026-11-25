// Language Service 

import { computed, effect, inject, Injectable, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';

export type LanguageCode = 'en' | 'fr' | 'ar';
export type LanguageRegion = 'US' | 'FR' | 'MA';

export interface Language {
  code: LanguageCode;
  region: LanguageRegion;
  label: string;
  dir: 'ltr' | 'rtl';
}

const STORAGE_KEY = 'locale';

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
    readonly dir = computed(() => this.current().dir);

    constructor() {
        effect(() => {
            const { code, dir } = this.current();
            document.documentElement.lang = code;
            document.documentElement.dir = dir;
            localStorage.setItem(STORAGE_KEY, code);

            void firstValueFrom(this.transloco.load(code)).then(() => {
                if (this.locale() === code) {
                    this.transloco.setActiveLang(code);
                }
            });
        });
    }
    setLocale(locale: LanguageCode) {
        this.locale.set(locale);
    }

    private readSavedLocale(): LanguageCode {
        const saved = localStorage.getItem(STORAGE_KEY) as LanguageCode | null;
        if (saved && this.languages.some(lang => lang.code === saved)) {
            return saved;
        }
        return 'en';
    }
}