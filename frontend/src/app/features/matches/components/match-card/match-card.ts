import { Component, inject, input } from '@angular/core';
import { Match } from '../../models/match.model';
import { RouterLink } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { Avatar } from '@/shared/components/avatar/avatar';
import { LanguageService } from '@/core/services/language.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-match-card',
  imports: [RouterLink, Avatar, TranslocoDirective],
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})

export class MatchCard {
  readonly match = input.required<Match>();
  readonly showBorder = input(true);
  private readonly language = inject(LanguageService);

  readonly matchDetailUrl = () => APP_ROUTES.matchDetail(this.match().id);

  readonly kickoffDate = () => new Intl.DateTimeFormat(this.language.locale(), {
    timeZone: 'Africa/Casablanca',
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(this.match().kickoffAt));

  readonly kickoffTime = () => new Intl.DateTimeFormat(this.language.locale(), {
    timeZone: 'Africa/Casablanca',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(this.match().kickoffAt));

  readonly scoreText = () => {
    const score = this.match().score;
    return score ? `${score.home} - ${score.away}` : 'VS';
  };

  readonly homeFlagUrl = () => this.flagUrl(this.match().homeTeam?.countryCode);
  readonly awayFlagUrl = () => this.flagUrl(this.match().awayTeam?.countryCode);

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
