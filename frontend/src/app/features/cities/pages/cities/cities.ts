import { Component, inject } from '@angular/core';
import { CitiesService } from '@/features/cities/cities.service';

@Component({
  selector: 'app-cities',
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
  imports: [],
})

export class Cities {

  private readonly citiesService = inject(CitiesService);

  protected readonly cities = this.citiesService.cities;
}

// =====================================================================
// core/api/load-state.ts
// Shared by every feature that fetches. Written once because the list,
// the detail and the city's matches all need the same three states.
// =====================================================================
import { Observable, catchError, map, of, startWith, switchMap } from 'rxjs';

export type LoadState<T> =
  | { status: 'loading' }
  | { status: 'success'; data: T }
  | { status: 'error'; error: unknown };

export const LOADING: LoadState<never> = { status: 'loading' };

/** On each trigger: emit loading, then success, or error. The catch sits
 *  inside switchMap so one failed request never ends the whole stream. */
export function switchToState<TTrigger, T>(request: (trigger: TTrigger) => Observable<T>) {
  return (source: Observable<TTrigger>): Observable<LoadState<T>> =>
    source.pipe(
      switchMap((trigger) =>
        request(trigger).pipe(
          map((data): LoadState<T> => ({ status: 'success', data })),
          catchError((error) => of<LoadState<T>>({ status: 'error', error })),
          startWith<LoadState<T>>(LOADING)
        )
      )
    );
}

// =====================================================================
// shared/utils/format-kickoff.ts
// Kickoff is UTC in the API; always display it in Moroccan time.
// =====================================================================
export function formatKickoff(iso: string, locale: string): string {
  return new Intl.DateTimeFormat(locale, {
    timeZone: 'Africa/Casablanca',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso));
}

// =====================================================================
// features/cities/cities.service.ts
// Owns the list state and the two detail calls. No state for the detail:
// it depends on the route, so the detail page holds it.
// =====================================================================
import { Injectable, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { ApiClient } from '@/core/api/client/api-client.service';
import { LanguageService } from '@/core/services/language.service';
import { PageResponse } from '@/shared/models/page-response';
import { Match } from '@/shared/models/match.model';
import { LOADING, LoadState, switchToState } from '@/core/api/load-state';
import { City, CityDetail } from './city.model';

const CITIES = '/cities'; // the client adds /api/v1

@Injectable({ providedIn: 'root' })
export class CitiesService {
  private readonly api = inject(ApiClient);
  private readonly language = inject(LanguageService);
  private readonly retryCount = signal(0);

  // Fires on a language change or a retry.
  private readonly trigger = computed(() => ({
    lang: this.language.locale(),
    retry: this.retryCount(),
  }));

  readonly list = toSignal(
    toObservable(this.trigger).pipe(
      switchToState(() =>
        this.api
          .get<PageResponse<City>>(CITIES, { page: 0, size: 50 })
          .pipe(map((page) => page.content))
      )
    ),
    { initialValue: LOADING as LoadState<City[]> }
  );

  retryList() {
    this.retryCount.update((n) => n + 1);
  }

  getDetail(id: string) {
    return this.api.get<CityDetail>(`${CITIES}/${id}`);
  }

  getMatches(id: string) {
    return this.api
      .get<PageResponse<Match>>(`${CITIES}/${id}/matches`, { page: 0, size: 50 })
      .pipe(map((page) => page.content));
  }
}

// =====================================================================
// features/cities/pages/cities/cities.ts
// =====================================================================
import { Component, computed, inject } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { CitiesService } from '../../cities.service';
import { CityCard } from '../../components/city-card/city-card';
import { CityCardSkeleton } from '../../components/city-card-skeleton/city-card-skeleton';
import { StateMessage } from '@/shared/components/state-message/state-message';

@Component({
  selector: 'app-cities',
  imports: [CityCard, CityCardSkeleton, StateMessage, TranslocoPipe],
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
})
export class Cities {
  private readonly service = inject(CitiesService);

  readonly skeletons = [1, 2, 3, 4, 5, 6];
  readonly status = computed(() => this.service.list().status);
  readonly cities = computed(() => {
    const state = this.service.list();
    return state.status === 'success' ? state.data : [];
  });

  retry() {
    this.service.retryList();
  }
}

/* features/cities/pages/cities/cities.html
<section class="cities">
  <header class="cities__header">
    <h1>{{ 'cities.title' | transloco }}</h1>
    <p>{{ 'cities.subtitle' | transloco }}</p>
  </header>

  @switch (status()) {
    @case ('loading') {
      <div class="cities__grid" aria-busy="true">
        @for (n of skeletons; track n) {
          <app-city-card-skeleton />
        }
        <span class="sr-only">{{ 'cities.loading' | transloco }}</span>
      </div>
    }
    @case ('error') {
      <app-state-message
        [title]="'cities.error.title' | transloco"
        [message]="'cities.error.message' | transloco"
        [actionLabel]="'cities.retry' | transloco"
        (action)="retry()" />
    }
    @case ('success') {
      @if (cities().length) {
        <div class="cities__grid">
          @for (city of cities(); track city.id) {
            <app-city-card [city]="city" />
          }
        </div>
      } @else {
        <app-state-message
          [title]="'cities.empty.title' | transloco"
          [message]="'cities.empty.message' | transloco" />
      }
    }
  }
</section>
*/

// =====================================================================
// features/cities/pages/city-detail/city-detail.ts
// =====================================================================
import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { filter, map } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';
import { LOADING, LoadState, switchToState } from '@/core/api/load-state';
import { Match } from '@/shared/models/match.model';
import { formatKickoff } from '@/shared/utils/format-kickoff';
import { StateMessage } from '@/shared/components/state-message/state-message';
import { CitiesService } from '../../cities.service';
import { City, CityDetail } from '../../city.model';

@Component({
  selector: 'app-city-detail',
  imports: [RouterLink, DecimalPipe, TranslocoPipe, StateMessage],
  templateUrl: './city-detail.html',
  styleUrl: './city-detail.scss',
})
export class CityDetailPage {
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(CitiesService);
  private readonly language = inject(LanguageService);
  private readonly retryCount = signal(0);

  // paramMap, not snapshot: moving from one city to another reuses this component.
  private readonly cityId = toSignal(
    this.route.paramMap.pipe(map((params) => params.get('cityId') ?? '')),
    { initialValue: this.route.snapshot.paramMap.get('cityId') ?? '' }
  );

  // One trigger for both requests: id, language, retry.
  private readonly trigger$ = toObservable(
    computed(() => ({
      id: this.cityId(),
      lang: this.language.locale(),
      retry: this.retryCount(),
    }))
  ).pipe(filter((t) => t.id !== ''));

  readonly detail = toSignal(
    this.trigger$.pipe(switchToState((t) => this.service.getDetail(t.id))),
    { initialValue: LOADING as LoadState<CityDetail> }
  );

  readonly matches = toSignal(
    this.trigger$.pipe(switchToState((t) => this.service.getMatches(t.id))),
    { initialValue: LOADING as LoadState<Match[]> }
  );

  readonly detailStatus = computed(() => this.detail().status);
  readonly matchesStatus = computed(() => this.matches().status);

  // Name and image from the already-loaded list, shown while the detail loads.
  private readonly preview = computed(() => {
    const list = this.service.list();
    return list.status === 'success'
      ? (list.data.find((c) => c.id === this.cityId()) ?? null)
      : null;
  });

  readonly city = computed<City | CityDetail | null>(() => {
    const state = this.detail();
    return state.status === 'success' ? state.data : this.preview();
  });

  readonly description = computed(() => {
    const state = this.detail();
    return state.status === 'success' ? state.data.description : null;
  });

  private readonly localeTag = computed(() => {
    const { code, region } = this.language.current();
    return `${code}-${region}`;
  });

  readonly rows = computed(() => {
    const state = this.matches();
    if (state.status !== 'success') return [];
    const now = new Date().toISOString();
    // ISO UTC strings sort correctly as text.
    const sorted = [...state.data].sort((a, b) => a.kickoffAt.localeCompare(b.kickoffAt));
    const nextId = sorted.find((m) => m.status === 'SCHEDULED' && m.kickoffAt > now)?.id;
    return sorted.map((match) => ({
      match,
      kickoff: formatKickoff(match.kickoffAt, this.localeTag()),
      isNext: match.id === nextId,
    }));
  });

  retry() {
    this.retryCount.update((n) => n + 1);
  }

  saveToTrip(match: Match) {
    // TODO: wire to the trips feature once it exists.
    console.warn('saveToTrip is not wired yet', match.id);
  }
}

/* features/cities/pages/city-detail/city-detail.html
<article class="city-detail">
  <a class="city-detail__back" routerLink="/cities">{{ 'cityDetail.back' | transloco }}</a>

  @if (city(); as c) {
    <header class="city-detail__hero" [class.city-detail__hero--no-image]="!c.imageUrl">
      @if (c.imageUrl) {
        <img [src]="c.imageUrl" [alt]="c.name" />
      }
      <h1>{{ c.name }}</h1>
    </header>

    <section class="city-detail__stadium">
      <h2>{{ 'cityDetail.stadium' | transloco }}</h2>
      <p>{{ c.stadiumName }}</p>
      @if (c.stadiumCapacity) {
        <p>{{ 'cityDetail.capacity' | transloco }}: {{ c.stadiumCapacity | number }}</p>
      }
    </section>
  } @else if (detailStatus() === 'error') {
    <app-state-message
      [title]="'cityDetail.error.title' | transloco"
      [message]="'cityDetail.error.message' | transloco"
      [actionLabel]="'cityDetail.retry' | transloco"
      (action)="retry()" />
  } @else {
    <div class="city-detail__hero city-detail__hero--loading" aria-busy="true"></div>
  }

  @if (detailStatus() === 'success' && description()) {
    <section class="city-detail__about">
      <h2>{{ 'cityDetail.about' | transloco }}</h2>
      <p>{{ description() }}</p>
    </section>
  } @else if (detailStatus() === 'error' && city()) {
    <app-state-message
      [title]="'cityDetail.error.title' | transloco"
      [message]="'cityDetail.error.message' | transloco"
      [actionLabel]="'cityDetail.retry' | transloco"
      (action)="retry()" />
  }

  <section class="city-detail__matches">
    <h2>{{ 'cityDetail.matches' | transloco }}</h2>
    <p class="city-detail__timezone">{{ 'matches.moroccoTime' | transloco }}</p>

    @switch (matchesStatus()) {
      @case ('loading') {
        <ul class="match-list" aria-busy="true">
          @for (n of [1, 2, 3]; track n) {
            <li class="skeleton skeleton--row"></li>
          }
        </ul>
      }
      @case ('error') {
        <app-state-message
          [title]="'cityDetail.matchesError.title' | transloco"
          [message]="'cityDetail.matchesError.message' | transloco"
          [actionLabel]="'cityDetail.retry' | transloco"
          (action)="retry()" />
      }
      @case ('success') {
        @if (rows().length) {
          <ul class="match-list">
            @for (row of rows(); track row.match.id) {
              <li class="match-row" [class.match-row--next]="row.isNext">
                @if (row.isNext) {
                  <span class="match-row__badge">{{ 'matches.next' | transloco }}</span>
                }
                <p class="match-row__teams">
                  {{ row.match.homeTeam?.name ?? ('matches.tbd' | transloco) }}
                  @if (row.match.score) {
                    <span>{{ row.match.score.home }} - {{ row.match.score.away }}</span>
                  } @else {
                    <span>{{ 'matches.vs' | transloco }}</span>
                  }
                  {{ row.match.awayTeam?.name ?? ('matches.tbd' | transloco) }}
                </p>
                <p class="match-row__meta">
                  {{ row.kickoff }} · {{ ('matches.stage.' + row.match.stage) | transloco }}
                  @if (row.match.group) {
                    · {{ 'matches.group' | transloco: { group: row.match.group } }}
                  }
                </p>
                <button type="button" class="match-row__save" (click)="saveToTrip(row.match)">
                  {{ 'matches.saveToTrip' | transloco }}
                </button>
              </li>
            }
          </ul>
        } @else {
          <app-state-message
            [title]="'cityDetail.noMatches.title' | transloco"
            [message]="'cityDetail.noMatches.message' | transloco" />
        }
      }
    }
  </section>
</article>
*/

// =====================================================================
// Routes. ASSUMED shape of app-routes.ts; add before the '**' entry.
// =====================================================================
// app-routes.ts:      ROUTE_PATTERNS.cityDetail = 'cities/:cityId'
// app.routes.ts:
// {
//   path: ROUTE_PATTERNS.cityDetail,
//   component: CityDetailPage,
//   title: 'AtlasMatch | City',
// },
// The city card's link must point to ['/cities', city().id].

// =====================================================================
// Translation keys to add (English; same structure for fr and ar)
// =====================================================================
// cities.title, cities.subtitle, cities.loading, cities.retry,
// cities.error.title, cities.error.message, cities.empty.title, cities.empty.message
// cityDetail.back, .stadium, .capacity, .about, .matches, .retry,
// cityDetail.error.title, .error.message, .matchesError.title, .matchesError.message,
// cityDetail.noMatches.title, .noMatches.message
// matches.moroccoTime ("Kickoff times are in Morocco time"), matches.next, matches.tbd,
// matches.vs, matches.saveToTrip, matches.group ("Group {{group}}"),
// matches.stage.GROUP_STAGE, .ROUND_OF_32, .ROUND_OF_16, .QUARTER_FINAL,
// .SEMI_FINAL, .THIRD_PLACE, .FINAL