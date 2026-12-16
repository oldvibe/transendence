import { TestBed } from '@angular/core/testing';
import { TranslocoService } from '@jsverse/transloco';
import { of } from 'rxjs';
import { LanguageService } from './language.service';

describe('LanguageService direction preference', () => {
  let previousLocale: string | null;
  let previousDirection: string | null;
  let previousDocumentLanguage: string;
  let previousDocumentDirection: string;

  beforeEach(() => {
    previousLocale = localStorage.getItem('locale');
    previousDirection = localStorage.getItem('atlasmatch-direction');
    previousDocumentLanguage = document.documentElement.lang;
    previousDocumentDirection = document.documentElement.dir;
    localStorage.removeItem('locale');
    localStorage.removeItem('atlasmatch-direction');
    TestBed.configureTestingModule({
      providers: [
        { provide: TranslocoService, useValue: { load: () => of({}), setActiveLang: () => undefined } },
      ],
    });
  });

  afterEach(() => {
    if (previousLocale === null) {
      localStorage.removeItem('locale');
    } else {
      localStorage.setItem('locale', previousLocale);
    }

    if (previousDirection === null) {
      localStorage.removeItem('atlasmatch-direction');
    } else {
      localStorage.setItem('atlasmatch-direction', previousDirection);
    }

    document.documentElement.lang = previousDocumentLanguage;
    document.documentElement.dir = previousDocumentDirection;
  });

  it('follows the selected language by default and persists manual direction overrides', () => {
    const service = TestBed.inject(LanguageService);
    service.setLocale('ar');
    expect(service.dir()).toBe('rtl');
    expect(localStorage.getItem('locale')).toBe('ar');

    service.setDirection('ltr');
    expect(service.dir()).toBe('ltr');
    expect(localStorage.getItem('atlasmatch-direction')).toBe('ltr');

    service.setDirection('auto');
    expect(service.dir()).toBe('rtl');
    expect(localStorage.getItem('atlasmatch-direction')).toBe('auto');
  });

  it('resets a manual direction preference when switching languages', () => {
    const service = TestBed.inject(LanguageService);
    service.setDirection('ltr');
    expect(service.dir()).toBe('ltr');

    service.setLocale('ar');

    expect(service.directionPreference()).toBe('auto');
    expect(service.dir()).toBe('rtl');
  });
});
