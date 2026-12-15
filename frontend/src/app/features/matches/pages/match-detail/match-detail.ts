import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { catchError, map, of, shareReplay, startWith, switchMap, take } from 'rxjs';
import { APP_ROUTES } from '@/app-routes';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { CityDetail } from '@/features/cities/city.model';
import { googleMapsUrl } from '@/shared/utils/google-maps-url';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { PageResponse } from '@/shared/models/page-response';
import { Match, MatchDetails, MatchStatus } from '../../models/match.model';
import { MatchesService } from '../../matches.service';

const STATUS_TRANSLATION_KEYS: Record<MatchStatus, string> = {
  SCHEDULED: 'matchCard.status.scheduled',
  ONGOING: 'matchCard.status.live',
  COMPLETED: 'matchCard.status.fullTime',
  POSTPONED: 'matchCard.status.postponed',
  CANCELLED: 'matchCard.status.cancelled',
};

const STATUS_ICONS: Record<MatchStatus, string> = {
  SCHEDULED: 'schedule',
  ONGOING: 'sensors',
  COMPLETED: 'check_circle',
  POSTPONED: 'event_busy',
  CANCELLED: 'cancel',
};

type MatchDetailState =
  | { status: 'loading' }
  | { status: 'success'; detail: MatchDetails }
  | { status: 'notFound' }
  | { status: 'error' };

type VenueState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'success'; city: CityDetail }
  | { status: 'error' };

type OtherMatchesState =
  | { status: 'idle' | 'loading' | 'error' }
  | { status: 'success'; matches: Match[]; cityId: string; hasMore: boolean };

const OTHER_MATCHES_LIMIT = 6;

@Component({
  selector: 'app-match-detail',
  templateUrl: './match-detail.html',
  imports: [
    DecimalPipe,
    EmptyMessage,
    ErrorMessage,
    RouterLink,
    TranslocoDirective,
  ],
})
export class MatchDetail {
  readonly googleMapsUrl = googleMapsUrl;
  private readonly route = inject(ActivatedRoute);
  private readonly routerMatches = inject(MatchesService);
  private readonly cities = inject(CitiesService);
  private readonly language = inject(LanguageService);
  private readonly titleService = inject(Title);
  private readonly transloco = inject(TranslocoService);
  private readonly retryCount = signal(0);
  private readonly venueRetryCount = signal(0);
  private readonly otherMatchesRetryCount = signal(0);
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  private readonly matchRequest = computed(() => ({
    matchId: this.routeParams().get('matchId'),
    locale: this.language.locale(),
    retry: this.retryCount(),
  }));

  private readonly matchState$ = toObservable(this.matchRequest).pipe(
    switchMap(({ matchId }) => {
      if (!matchId) {
        return of<MatchDetailState>({ status: 'notFound' });
      }

      return this.routerMatches.getDetail(matchId).pipe(
        map((detail): MatchDetailState => ({ status: 'success', detail })),
        startWith<MatchDetailState>({ status: 'loading' }),
        catchError((error: unknown) =>
          of<MatchDetailState>(
            error instanceof HttpErrorResponse && error.status === 404
              ? { status: 'notFound' }
              : { status: 'error' },
          ),
        ),
      );
    }),
    shareReplay({ bufferSize: 1, refCount: true }),
  );

  readonly state = toSignal(this.matchState$, {
    initialValue: { status: 'loading' } as MatchDetailState,
  });
  readonly matchDetail = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.detail : null;
  });

  private readonly venueRequest = computed(() => ({
    state: this.state(),
    locale: this.language.locale(),
    retry: this.venueRetryCount(),
  }));

  readonly venueState = toSignal(
    toObservable(this.venueRequest).pipe(
      switchMap(({ state }) => {
        if (state.status !== 'success') {
          return of<VenueState>({ status: 'idle' });
        }

        return this.cities.getDetail(state.detail.match.location.cityId).pipe(
          map((city): VenueState => ({ status: 'success', city })),
          startWith<VenueState>({ status: 'loading' }),
          catchError(() => of<VenueState>({ status: 'error' })),
        );
      }),
    ),
    { initialValue: { status: 'idle' } as VenueState },
  );
  readonly cityDetail = computed(() => {
    const state = this.venueState();
    return state.status === 'success' ? state.city : null;
  });

  private readonly otherMatchesRequest = computed(() => ({
    state: this.state(),
    locale: this.language.locale(),
    retry: this.otherMatchesRetryCount(),
  }));

  readonly otherMatchesState = toSignal(
    toObservable(this.otherMatchesRequest).pipe(
      switchMap(({ state }) => {
        if (state.status !== 'success') {
          return of<OtherMatchesState>({ status: 'idle' });
        }

        const currentMatch = state.detail.match;
        const cityId = currentMatch.location.cityId;
        return this.routerMatches.getPage({
          cityId,
          page: 0,
          size: 12,
          sort: 'kickoffAt,asc',
        }).pipe(
          map((response: PageResponse<Match>): OtherMatchesState => {
            const currentMatchIncluded = response.content.some(
              (match) => match.id === currentMatch.id,
            );
            const matches = response.content
              .filter((match) => match.id !== currentMatch.id)
              .sort((first, second) => first.kickoffAt.localeCompare(second.kickoffAt));

            return {
              status: 'success',
              matches: matches.slice(0, OTHER_MATCHES_LIMIT),
              cityId,
              hasMore:
                matches.length > OTHER_MATCHES_LIMIT ||
                response.totalElements > OTHER_MATCHES_LIMIT + Number(currentMatchIncluded),
            };
          }),
          startWith<OtherMatchesState>({ status: 'loading' }),
          catchError(() => of<OtherMatchesState>({ status: 'error' })),
        );
      }),
    ),
    { initialValue: { status: 'idle' } as OtherMatchesState },
  );

  readonly skeletons = [0, 1];
  readonly retry = () => this.retryCount.update((count) => count + 1);
  readonly retryVenue = () => this.venueRetryCount.update((count) => count + 1);
  readonly retryOtherMatches = () =>
    this.otherMatchesRetryCount.update((count) => count + 1);

  statusLabelKey(match: Match): string {
    return STATUS_TRANSLATION_KEYS[match.status];
  }

  statusIcon(match: Match): string {
    return STATUS_ICONS[match.status];
  }

  scoreline(match: Match): string {
    return match.score ? `${match.score.home} : ${match.score.away}` : '— : —';
  }

  kickoffLabel(match: Match): string {
    const locale = this.language.locale();
    const kickoff = new Date(match.kickoffAt);
    const date = new Intl.DateTimeFormat(locale, {
      timeZone: 'Africa/Casablanca',
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    }).format(kickoff);
    const time = new Intl.DateTimeFormat(locale, {
      timeZone: 'Africa/Casablanca',
      hour: '2-digit',
      minute: '2-digit',
      timeZoneName: 'short',
    }).format(kickoff);

    return `${date} · ${time}`;
  }

  venueLine(match: Match): string {
    return `${match.location.stadiumName} · ${match.location.cityName}`;
  }

  matchUrl(match: Match): string {
    return APP_ROUTES.matchDetail(match.id);
  }

  cityGuideUrl(cityId: string): string {
    return APP_ROUTES.cityDetail(cityId);
  }

  playerName(detail: MatchDetails, playerId: string): string {
    const players = [...(detail.homeTeamDetails?.squad ?? []), ...(detail.awayTeamDetails?.squad ?? [])];
    return players.find((player) => player.id === playerId)?.name ?? playerId;
  }

  teamName(detail: MatchDetails, teamId: string): string {
    return [detail.homeTeamDetails, detail.awayTeamDetails].find((team) => team?.id === teamId)?.name ?? teamId;
  }

  constructor() {
    effect((onCleanup) => {
      const state = this.state();
      const locale = this.language.locale();
      const title$ = state.status === 'success'
        ? this.transloco.selectTranslate<string>(
            'matchDetailPage.toBeDecided',
            {},
            locale,
          ).pipe(
            switchMap((toBeDecided) =>
              this.transloco.selectTranslate<string>(
                'matchDetailPage.browserTitle',
                {
                  home: state.detail.match.homeTeam?.name ?? toBeDecided,
                  away: state.detail.match.awayTeam?.name ?? toBeDecided,
                },
                locale,
              ),
            ),
          )
        : this.transloco.selectTranslate<string>('titles.matches', {}, locale);
      const subscription = title$.pipe(take(1)).subscribe((title) => {
        this.titleService.setTitle(title);
      });

      onCleanup(() => subscription.unsubscribe());
    });
  }
}
