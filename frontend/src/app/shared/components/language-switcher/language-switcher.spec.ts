import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { LanguageService } from '@/core/services/language.service';
import { translocoTesting } from '../../../testing/transloco-testing';
import { LanguageSwitcher } from './language-switcher';

describe('language switcher', () => {
  const setLocale = vi.fn();
  const locale = signal<'en' | 'fr' | 'ar'>('en');

  function render(): ComponentFixture<LanguageSwitcher> {
    TestBed.configureTestingModule({
      imports: [LanguageSwitcher, translocoTesting()],
      providers: [{
        provide: LanguageService,
        useValue: {
          locale,
          dir: () => 'ltr',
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
    return fixture;
  }

  it('marks the active language in the menu and switches on click', () => {
    const fixture = render();
    fixture.nativeElement.querySelector('button').click();
    fixture.detectChanges();
    const options = Array.from(document.querySelectorAll<HTMLElement>('[role="menuitemradio"]'));

    expect(options.map((option) => option.getAttribute('aria-checked'))).toEqual(['true', 'false', 'false']);

    options[1].click();

    expect(setLocale).toHaveBeenCalledWith('fr');
  });
});
