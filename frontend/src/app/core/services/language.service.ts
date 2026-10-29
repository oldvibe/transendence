// Language Service 

import { computed, effect, inject, Injectable, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';

export type LanguageCode = 'en' | 'fr' | 'ar';

export interface Language {
  code: LanguageCode;
  label: string;
  dir: 'ltr' | 'rtl';
}

const STORAGE_KEY = 'locale';

@Injectable({ providedIn: 'root' })
export class LanguageService {
    private readonly transloco = inject<TranslocoService>(TranslocoService);
    
    readonly languages: readonly Language[] = [
        { code: 'en', label: 'English', dir: 'ltr' },
        { code: 'fr', label: 'Français', dir: 'ltr' },
        { code: 'ar', label: 'العربية', dir: 'rtl' },
    ];

    readonly locale = signal<LanguageCode>(this.readSavedLocale());
    readonly current = computed(() => this.languages.find(lang => lang.code === this.locale())!);
    readonly dir = computed(() => this.current().dir);

    constructor() {
        effect(() => {
            const { code, dir } = this.current();
            this.transloco.setActiveLang(code);
            document.documentElement.lang = code;
            document.documentElement.dir = dir;
            localStorage.setItem(STORAGE_KEY, code);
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