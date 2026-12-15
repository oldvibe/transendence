import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { ProgressBar } from '@/shared/components/progress-bar/progress-bar';

interface HomeLink {
  key: string;
  url: string;
}

interface FeaturedCity extends HomeLink {
  image: string;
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
  imports: [RouterLink, TranslocoDirective, ProgressBar],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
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
      image: 'assets/images/cities/casablanca.jpg',
      altKey: 'home.cities.items.casablanca.imageAlt',
      url: APP_ROUTES.cities,
    },
    {
      key: 'marrakech',
      image: 'assets/images/cities/marrakech.jpg',
      altKey: 'home.cities.items.marrakech.imageAlt',
      url: APP_ROUTES.cities,
    },
    {
      key: 'tangier',
      image: 'assets/images/cities/tangier.jpg',
      altKey: 'home.cities.items.tangier.imageAlt',
      url: APP_ROUTES.cities,
    },
  ];

  /** Placeholder fixtures until the match service is wired into the home page. */
  readonly matchdays: HomeLink[] = [
    { key: 'casablanca', url: APP_ROUTES.matches },
    { key: 'rabat', url: APP_ROUTES.matches },
    { key: 'marrakech', url: APP_ROUTES.matches },
  ];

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
