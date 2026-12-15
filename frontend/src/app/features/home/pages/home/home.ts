import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { APP_ROUTES } from '@/app-routes';
import { LanguageService } from '@/core/services/language.service';
import { CASABLANCA_SKYLINE, CityPhoto, MARRAKECH_KOUTOUBIA, TANGIER_PORT } from '@/features/cities/city-photo-gallery';
import { MatchCard } from '@/features/matches/components/match-card/match-card';
import { MatchesService } from '@/features/matches/matches.service';
import { Match } from '@/features/matches/models/match.model';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { Placeholder } from '@/shared/components/placeholder/placeholder';
/** Interactive 3D World Cup 2030 globe embedded in the home hero section. */
import { WorldCupGlobe } from '../../globe/world-cup-globe';

const UPCOMING_MATCHES = 3;

type UpcomingState =
  | { status: 'loading' }
  | { status: 'success'; matches: Match[] }
  | { status: 'error' };

interface HomeLink {
  key: string;
  url: string;
}

interface FeaturedCity extends HomeLink {
  photo: CityPhoto;
  altKey: string;
}

interface DiscoverCard extends HomeLink {
  icon: string;
}

interface ItineraryItem {
  key: string;
  icon: string;
}

@Component({
  selector: 'app-home',
  // Includes `WorldCupGlobe` so `<app-world-cup-globe />` can render in the hero section.
  imports: [EmptyMessage, ErrorMessage, MatchCard, Placeholder, RouterLink, TranslocoDirective, WorldCupGlobe],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  private readonly matchesService = inject(MatchesService);
  private readonly language = inject(LanguageService);
  private readonly retryCount = signal(0);

  readonly routes = APP_ROUTES;

  readonly heroImage = 'assets/images/hero/stadium-molay-abdellah.jpg';
  readonly discoveryImage = 'assets/images/discovery-mint-tea.jpg';

  readonly hostCities: HomeLink[] = [
    { key: 'casablanca', url: APP_ROUTES.cities },
    { key: 'rabat', url: APP_ROUTES.cities },
    { key: 'marrakech', url: APP_ROUTES.cities },
    { key: 'tangier', url: APP_ROUTES.cities },
    { key: 'fez', url: APP_ROUTES.cities },
    { key: 'agadir', url: APP_ROUTES.cities },
  ];

  readonly featuredCities: FeaturedCity[] = [
    {
      key: 'casablanca',
      photo: CASABLANCA_SKYLINE,
      altKey: 'home.cities.items.casablanca.imageAlt',
      url: APP_ROUTES.cities,
    },
    {
      key: 'marrakech',
      photo: MARRAKECH_KOUTOUBIA,
      altKey: 'home.cities.items.marrakech.imageAlt',
      url: APP_ROUTES.cities,
    },
    {
      key: 'tangier',
      photo: TANGIER_PORT,
      altKey: 'home.cities.items.tangier.imageAlt',
      url: APP_ROUTES.cities,
    },
  ];

  readonly skeletons = Array.from({ length: UPCOMING_MATCHES });

  /** The next matches from the API, reloaded when the language changes or the user retries. */
  readonly upcoming = toSignal(
    toObservable(computed(() => ({ locale: this.language.locale(), retry: this.retryCount() }))).pipe(
      switchMap(() =>
        this.matchesService
          .getPage({
            size: UPCOMING_MATCHES,
            sort: 'kickoffAt,asc',
            dateFrom: new Date().toISOString().slice(0, 10),
          })
          .pipe(
            map((page): UpcomingState => ({ status: 'success', matches: page.content })),
            startWith<UpcomingState>({ status: 'loading' }),
            catchError(() => of<UpcomingState>({ status: 'error' })),
          ),
      ),
    ),
    { initialValue: { status: 'loading' } as UpcomingState },
  );

  readonly retry = () => this.retryCount.update((count) => count + 1);

  readonly discovery: DiscoverCard[] = [
    { key: 'hotels', icon: 'hotel', url: APP_ROUTES.hotels },
    { key: 'restaurants', icon: 'restaurant', url: APP_ROUTES.restaurants },
    { key: 'places', icon: 'explore', url: APP_ROUTES.places },
    { key: 'transport', icon: 'train', url: APP_ROUTES.transport },
  ];

  readonly itinerary: ItineraryItem[] = [
    { key: 'hotel', icon: 'hotel' },
    { key: 'match', icon: 'sports_soccer' },
    { key: 'dinner', icon: 'restaurant' },
  ];
}
