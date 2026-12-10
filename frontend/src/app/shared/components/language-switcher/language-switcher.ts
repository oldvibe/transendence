import { Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageCode, LanguageService } from '@/core/services/language.service';

@Component({
  selector: 'app-language-switcher',
  imports: [TranslocoDirective],
  templateUrl: './language-switcher.html',
})
export class LanguageSwitcher {
  private readonly language = inject(LanguageService);

  readonly languages = this.language.languages;
  readonly locale = this.language.locale;

  select(code: LanguageCode): void {
    if (code !== this.locale()) {
      this.language.setLocale(code);
    }
  }
}
