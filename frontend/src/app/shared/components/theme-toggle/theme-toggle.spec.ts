import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { ThemeService } from '@/core/services/theme.service';
import { translocoTesting } from '../../../testing/transloco-testing';
import { ThemeToggle } from './theme-toggle';

describe('theme toggle', () => {
  const toggle = vi.fn();

  function render(preference: 'light' | 'dark'): HTMLElement {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [ThemeToggle, translocoTesting()],
      providers: [{ provide: ThemeService, useValue: { preference: signal(preference), toggle } }],
    });
    const fixture = TestBed.createComponent(ThemeToggle);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('exposes the pressed state and toggles the theme', () => {
    const button = render('dark').querySelector('button')!;

    expect(button.getAttribute('aria-pressed')).toBe('true');
    expect(button.getAttribute('aria-label')).toBe('Switch to light theme');

    button.click();

    expect(toggle).toHaveBeenCalledOnce();
  });

  it('offers switching to dark mode when light is active', () => {
    const button = render('light').querySelector('button')!;

    expect(button.getAttribute('aria-pressed')).toBe('false');
    expect(button.getAttribute('aria-label')).toBe('Switch to dark theme');
  });
});
