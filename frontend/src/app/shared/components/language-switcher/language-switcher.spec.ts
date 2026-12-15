import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { LanguageService } from '@/core/services/language.service';
import { translocoTesting } from '../../../testing/transloco-testing';
import { LanguageSwitcher } from './language-switcher';

describe('language switcher', () => {
  const setLocale = vi.fn();
  const locale = signal<'en' | 'fr' | 'ar'>('en');

  function render(): HTMLElement {
    TestBed.configureTestingModule({
      imports: [LanguageSwitcher, translocoTesting()],
      providers: [{
        provide: LanguageService,
        useValue: {
          locale,
          setLocale,
          languages: [
            { code: 'en', region: 'US', label: 'English', dir: 'ltr' },
            { code: 'fr', region: 'FR', label: 'Français', dir: 'ltr' },
            { code: 'ar', region: 'MA', label: 'العربية', dir: 'rtl' },
          ],
        },
      }],
    });
    const fixture = TestBed.createComponent(LanguageSwitcher);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('marks the active language as pressed and switches on click', () => {
    const element = render();
    const buttons = Array.from(element.querySelectorAll('button'));

    expect(buttons.map((button) => button.getAttribute('aria-pressed'))).toEqual(['true', 'false', 'false']);

    buttons[1].click();

    expect(setLocale).toHaveBeenCalledWith('fr');
  });
});
