import { Component, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatIconModule } from '@angular/material/icon';
import { Match, MatchStatus } from '../../models/match.model';
import { RouterLink } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { LanguageService } from '@/core/services/language.service';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';

const STATUS_TRANSLATION_KEYS: Record<MatchStatus, string> = {
  SCHEDULED: '',
  ONGOING: 'matchCard.status.live',
  COMPLETED: 'matchCard.status.fullTime',
  POSTPONED: 'matchCard.status.postponed',
  CANCELLED: 'matchCard.status.cancelled',
};

@Component({
  selector: 'app-match-card',
  imports: [RouterLink, MatIconModule, TranslocoDirective],
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})
export class MatchCard {
  readonly match = input.required<Match>();
  readonly interactive = input(true);
  readonly showBorder = input(true);
  readonly showLocation = input(true);
  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);

  readonly toBeDecided = toSignal(
    this.transloco.selectTranslate<string>('matchCard.toBeDecided'),
    { initialValue: '' },
  );

  readonly matchDetailUrl = computed(() => APP_ROUTES.matchDetail(this.match().id));
  readonly homeTeamName = computed(() => this.match().homeTeam?.name ?? this.toBeDecided());
  readonly awayTeamName = computed(() => this.match().awayTeam?.name ?? this.toBeDecided());
  readonly statusTranslationKey = computed(() => STATUS_TRANSLATION_KEYS[this.match().status]);
  readonly stageTranslationKey = computed(() => `matchCard.stages.${this.match().stage}`);

  readonly kickoffDate = computed(() => {
    const locale = this.language.locale();
    return new Intl.DateTimeFormat(locale, {
      timeZone: 'Africa/Casablanca',
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    }).format(new Date(this.match().kickoffAt));
  });

  readonly kickoffTime = computed(() => {
    const locale = this.language.locale();
    return new Intl.DateTimeFormat(locale, {
      timeZone: 'Africa/Casablanca',
      hour: '2-digit',
      minute: '2-digit',
      timeZoneName: 'short',
    }).format(new Date(this.match().kickoffAt));
  });

  readonly homeFlagUrl = computed(() => this.flagUrl(this.match().homeTeam?.countryCode));
  readonly awayFlagUrl = computed(() => this.flagUrl(this.match().awayTeam?.countryCode));
  readonly failedHomeFlagUrl = signal<string | null>(null);
  readonly failedAwayFlagUrl = signal<string | null>(null);

  readonly onHomeFlagError = (url: string) => this.failedHomeFlagUrl.set(url);
  readonly onAwayFlagError = (url: string) => this.failedAwayFlagUrl.set(url);

  private flagUrl(countryCode: string | null | undefined): string | null {
    if (!countryCode) {
      return null;
    }

    const normalizedCode = countryCode.trim().toUpperCase();
    if (/^[A-Z]{2}$/.test(normalizedCode)) {
      return `/assets/flags/svg/${normalizedCode.toLowerCase()}.svg`;
    }

    return /^[A-Z]{3}$/.test(normalizedCode)
      ? `/assets/flags/svg/${normalizedCode}.svg`
      : null;
  }

}
