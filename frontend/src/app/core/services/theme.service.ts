import { DOCUMENT } from '@angular/common';
import { inject, Injectable, signal } from '@angular/core';

export type ThemePreference = 'light' | 'dark';

const STORAGE_KEY = 'atlasmatch-theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  readonly preference = signal<ThemePreference>(this.readSavedPreference());

  constructor() {
    this.apply(this.preference());
  }

  setPreference(preference: ThemePreference): void {
    this.preference.set(preference);
    this.apply(preference);
  }

  toggle(): void {
    this.setPreference(this.preference() === 'dark' ? 'light' : 'dark');
  }

  private apply(preference: ThemePreference): void {
    localStorage.setItem(STORAGE_KEY, preference);
    const root = this.document.documentElement;
    root.setAttribute('data-theme', preference);
    root.classList.toggle('dark', preference === 'dark');
  }

  private readSavedPreference(): ThemePreference {
    return localStorage.getItem(STORAGE_KEY) === 'light' ? 'light' : 'dark';
  }
}
