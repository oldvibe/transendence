import { Component, computed, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ThemeService } from '@/core/services/theme.service';

@Component({
  selector: 'app-theme-toggle',
  imports: [TranslocoDirective],
  templateUrl: './theme-toggle.html',
})
export class ThemeToggle {
  private readonly theme = inject(ThemeService);

  readonly isDark = computed(() => this.theme.preference() === 'dark');

  toggle(): void {
    this.theme.toggle();
  }
}
