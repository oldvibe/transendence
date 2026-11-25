import { Component, input } from '@angular/core';
import { Match } from '../../models/match.model';
import { RouterLink } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { Avatar } from '@/shared/components/avatar/avatar';

const FIFA_TO_ISO2: Record<string, string> = {
  MAR: 'ma',
  NED: 'nl',
  ARG: 'ar',
  FRA: 'fr',
  ENG: 'gb-eng',
  USA: 'us',
  ESP: 'es',
  BRA: 'br',
  CRO: 'hr',
  GER: 'de',
  POR: 'pt',
  SEN: 'sn',
  URU: 'uy',
  JPN: 'jp',
  NGA: 'ng',
  BEL: 'be',
  EGY: 'eg',
};

@Component({
  selector: 'app-match-card',
  imports: [RouterLink, Avatar],
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})

export class MatchCard {
  readonly match = input.required<Match>();

  readonly cityDetailUrl = () => APP_ROUTES.cityDetail(this.match().location.cityId);

  readonly kickoffDate = () => new Intl.DateTimeFormat(undefined, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(this.match().kickoffAt));

  readonly kickoffTime = () => new Intl.DateTimeFormat(undefined, {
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

    const iso2Code = FIFA_TO_ISO2[normalizedCode];
    return iso2Code ? `/assets/flags/svg/${iso2Code}.svg` : null;
  }
}
