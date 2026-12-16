import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  let previousPreference: string | null;
  let previousDataTheme: string | null;
  let previouslyDark: boolean;

  beforeEach(() => {
    previousPreference = localStorage.getItem('atlasmatch-theme');
    previousDataTheme = document.documentElement.getAttribute('data-theme');
    previouslyDark = document.documentElement.classList.contains('dark');
    localStorage.removeItem('atlasmatch-theme');
    document.documentElement.removeAttribute('data-theme');
    document.documentElement.classList.remove('dark');
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    if (previousPreference === null) {
      localStorage.removeItem('atlasmatch-theme');
    } else {
      localStorage.setItem('atlasmatch-theme', previousPreference);
    }

    if (previousDataTheme === null) {
      document.documentElement.removeAttribute('data-theme');
    } else {
      document.documentElement.setAttribute('data-theme', previousDataTheme);
    }
    document.documentElement.classList.toggle('dark', previouslyDark);
  });

  it('applies and persists theme selections', () => {
    const service = TestBed.inject(ThemeService);
    service.setPreference('light');

    expect(service.preference()).toBe('light');
    expect(localStorage.getItem('atlasmatch-theme')).toBe('light');
    expect(document.documentElement.getAttribute('data-theme')).toBe('light');
    expect(document.documentElement.classList.contains('dark')).toBe(false);

    service.toggle();

    expect(service.preference()).toBe('dark');
    expect(localStorage.getItem('atlasmatch-theme')).toBe('dark');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
    expect(document.documentElement.classList.contains('dark')).toBe(true);
  });
});
