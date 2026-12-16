import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, forkJoin, map, of, startWith, switchMap } from 'rxjs';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { googleMapsUrl } from '@/shared/utils/google-maps-url';
import { Badge } from '@/shared/components/badge/badge';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { MatchCard } from '@/features/matches/components/match-card/match-card';
import { Match } from '@/features/matches/models/match.model';
import { MatchesService } from '@/features/matches/matches.service';
import { CityDetail as CityDetailModel, CityHotel, CityPlace, CityRestaurant, CityTransport } from '../../city.model';
import { CitiesService } from '../../cities.service';
import { CITY_PHOTO_GALLERY } from '../../city-photo-gallery';

type CityDetailState =
  | { status: 'loading' }
  | { status: 'error' }
  | {
      status: 'success';
      city: CityDetailModel;
      matches: Match[];
      places: CityPlace[];
      hotels: CityHotel[];
      restaurants: CityRestaurant[];
      transport: CityTransport[];
    };

type CityLocationCategory = 'stadium' | 'attraction' | 'fan-zone' | 'event' | 'station' | 'transport' | 'hotel' | 'restaurant';
type CityLocationFilter = 'all' | CityLocationCategory;

interface CityLocation {
  id: string;
  category: CityLocationCategory;
  name: string;
  lat: number;
  lon: number;
  imageUrl: string | null;
  detail: string | null;
}

@Component({
  selector: 'app-city-detail',
  imports: [RouterLink, DecimalPipe, TranslocoDirective, Badge, ErrorMessage, MatchCard],
  templateUrl: './city-detail.html',
})
export class CityDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly citiesService = inject(CitiesService);
  private readonly matchesService = inject(MatchesService);

  readonly activeCategory = signal<CityLocationFilter>('all');
  readonly locationCategories: CityLocationFilter[] = [
    'all', 'stadium', 'attraction', 'fan-zone', 'event', 'station', 'transport', 'hotel', 'restaurant',
  ];
  readonly locationIcons: Record<CityLocationCategory, string> = {
    stadium: 'stadium',
    attraction: 'attractions',
    'fan-zone': 'celebration',
    event: 'event',
    station: 'train',
    transport: 'directions_transit',
    hotel: 'hotel',
    restaurant: 'restaurant',
  };

  readonly state = toSignal(
    this.route.paramMap.pipe(
      switchMap((params) => {
        const id = params.get('cityId');
        if (!id) return of<CityDetailState>({ status: 'error' });

        return this.citiesService.getDetail(id).pipe(
          switchMap((city) =>
            forkJoin({
              matches: this.matchesService.getPage({ cityId: id, size: 100, sort: 'kickoffAt,asc' }).pipe(
                map((page) => page.content),
                catchError(() => of([] as Match[])),
              ),
              places: this.citiesService.getPlaces(id).pipe(
                map((page) => page.content),
                catchError(() => of([] as CityPlace[])),
              ),
              hotels: this.citiesService.getHotels(id).pipe(
                map((page) => page.content),
                catchError(() => of([] as CityHotel[])),
              ),
              restaurants: this.citiesService.getRestaurants(id).pipe(
                map((page) => page.content),
                catchError(() => of([] as CityRestaurant[])),
              ),
              transport: this.citiesService.getTransport(id).pipe(
                map((page) => page.content),
                catchError(() => of([] as CityTransport[])),
              ),
            }).pipe(
              map(({ matches, places, hotels, restaurants, transport }): CityDetailState => ({
                status: 'success',
                city,
                matches: matches
                  .filter((match) => match.status !== 'COMPLETED' && match.status !== 'CANCELLED')
                  .filter((match) => new Date(match.kickoffAt).getTime() >= Date.now())
                  .sort((a, b) => a.kickoffAt.localeCompare(b.kickoffAt))
                  .slice(0, 3),
                places,
                hotels,
                restaurants,
                transport,
              })),
            ),
          ),
          catchError(() => of<CityDetailState>({ status: 'error' })),
          startWith<CityDetailState>({ status: 'loading' }),
        );
      }),
    ),
    { initialValue: { status: 'loading' } as CityDetailState },
  );

  readonly city = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.city : null;
  });
  /** Local photos of the city; empty when none are stored for its slug. */
  readonly gallery = computed(() => {
    const city = this.city();
    return city ? CITY_PHOTO_GALLERY[city.slug] ?? [] : [];
  });
  readonly matches = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.matches : [];
  });
  readonly places = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.places : [];
  });
  readonly hotels = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.hotels : [];
  });
  readonly restaurants = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.restaurants : [];
  });
  readonly transport = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.transport : [];
  });

  readonly attractions = computed(() =>
    this.places().filter((place: CityPlace) => place.type === 'ATTRACTION').slice(0, 4),
  );
  readonly fanZones = computed(() =>
    this.places()
      .filter((place: CityPlace) => place.type === 'FAN_ZONE' || place.type === 'EVENT')
      .slice(0, 3),
  );

  readonly matchesUrl = computed(() => {
    const city = this.city();
    return city ? { url: APP_ROUTES.matches, queryParams: { cityId: city.id } } : null;
  });
  readonly placesUrl = computed(() => this.catalogUrl(APP_ROUTES.places));
  readonly hotelsUrl = computed(() => this.catalogUrl(APP_ROUTES.hotels));
  readonly restaurantsUrl = computed(() => this.catalogUrl(APP_ROUTES.restaurants));
  readonly transportUrl = computed(() => this.catalogUrl(APP_ROUTES.transport));

  readonly locations = computed<CityLocation[]>(() => {
    const city = this.city();
    if (!city) return [];
    const locations: CityLocation[] = [];
    // No image: the city photo is not a photo of the stadium.
    if (city.stadiumLat != null && city.stadiumLon != null) {
      locations.push({
        id: `stadium-${city.id}`,
        category: 'stadium',
        name: city.stadiumName,
        lat: city.stadiumLat,
        lon: city.stadiumLon,
        imageUrl: null,
        detail: null,
      });
    }
    for (const place of this.places()) {
      if (place.lat === null || place.lon === null) continue;
      locations.push({
        id: `place-${place.id}`,
        category: place.type === 'FAN_ZONE' ? 'fan-zone'
          : place.type === 'EVENT' ? 'event'
          : place.type === 'STATION' ? 'station'
          : 'attraction',
        name: place.name,
        lat: place.lat,
        lon: place.lon,
        imageUrl: place.imageUrl,
        detail: place.address,
      });
    }
    for (const item of this.transport()) {
      if (item.lat === null || item.lon === null) continue;
      locations.push({
        id: `transport-${item.id}`,
        category: 'transport',
        name: item.name,
        lat: item.lat,
        lon: item.lon,
        imageUrl: null,
        detail: item.description,
      });
    }
    for (const item of this.hotels()) {
      if (item.lat === null || item.lon === null) continue;
      locations.push({
        id: `hotel-${item.id}`,
        category: 'hotel',
        name: item.name,
        lat: item.lat,
        lon: item.lon,
        imageUrl: item.imageUrl,
        detail: item.address,
      });
    }
    for (const item of this.restaurants()) {
      if (item.lat === null || item.lon === null) continue;
      locations.push({
        id: `restaurant-${item.id}`,
        category: 'restaurant',
        name: item.name,
        lat: item.lat,
        lon: item.lon,
        imageUrl: item.imageUrl,
        detail: item.address,
      });
    }
    return locations;
  });

  readonly filteredLocations = computed(() => {
    const category = this.activeCategory();
    return this.locations().filter((location) => category === 'all' || location.category === category);
  });

  setCategory(category: CityLocationFilter): void {
    this.activeCategory.set(category);
  }

  googleMapsUrl(location: CityLocation): string | null {
    return googleMapsUrl(location.lat, location.lon);
  }

  private catalogUrl(baseUrl: string): { url: string; queryParams: { cityId: string } } | null {
    const city = this.city();
    return city ? { url: baseUrl, queryParams: { cityId: city.id } } : null;
  }
}
