import { Component, computed, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageCode, LanguageService } from '@/core/services/language.service';
import { Dropdown } from '@/shared/components/dropdown/dropdown';

@Component({
  selector: 'app-language-switcher',
  imports: [Dropdown, TranslocoDirective],
  templateUrl: './language-switcher.html',
})
export class LanguageSwitcher {
  private readonly language = inject(LanguageService);

  readonly languages = this.language.languages;
  readonly locale = this.language.locale;
  readonly currentLanguage = computed(
    () => this.languages.find(language => language.code === this.locale())?.label ?? this.locale(),
  );

  select(code: LanguageCode): void {
    if (code !== this.locale()) {
      this.language.setLocale(code);
    }
  }
}
