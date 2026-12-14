import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { LanguageService } from '@/core/services/language.service';
import { translocoTesting } from '../../../testing/transloco-testing';
import { LanguageSwitcher } from './language-switcher';

describe('language switcher', () => {
  const setLocale = vi.fn();
  const locale = signal<'en' | 'fr' | 'ar'>('en');

  function render() {
    setLocale.mockClear();
    locale.set('en');
    TestBed.configureTestingModule({
      imports: [LanguageSwitcher, translocoTesting()],
      providers: [{
        provide: LanguageService,
        useValue: {
          locale,
          setLocale,
          dir: () => 'ltr',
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
    return { element: fixture.nativeElement as HTMLElement, component: fixture.componentInstance };
  }

  it('shows the current language on a closed menu trigger', () => {
    const { element } = render();
    const trigger = element.querySelector('button[aria-haspopup="menu"]');

    expect(trigger).not.toBeNull();
    expect(trigger?.textContent).toContain('English');
    expect(trigger?.getAttribute('aria-expanded')).toBe('false');
  });

  it('switches to another language and ignores the active one', () => {
    const { component } = render();

    component.select('en');
    expect(setLocale).not.toHaveBeenCalled();

    component.select('fr');
    expect(setLocale).toHaveBeenCalledWith('fr');
  });
});
