import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, forkJoin, map, of, startWith, switchMap } from 'rxjs';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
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

export interface CityMapMarker {
  id: string;
  category: 'stadium' | 'attraction' | 'fan-zone' | 'event' | 'transport' | 'hotel' | 'restaurant';
  name: string;
  lat: number;
  lon: number;
  imageUrl: string | null;
  detail: string | null;
  detailUrl: string | null;
}

@Component({
  selector: 'app-city-detail',
  imports: [RouterLink, DecimalPipe, TranslocoDirective, MatchCard],
  templateUrl: './city-detail.html',
  styleUrl: './city-detail.scss',
})
export class CityDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly citiesService = inject(CitiesService);
  private readonly matchesService = inject(MatchesService);

  readonly activeCategory = signal<string>('all');
  readonly selectedMarkerId = signal<string | null>(null);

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

  readonly mapMarkers = computed<CityMapMarker[]>(() => {
    const city = this.city();
    if (!city) return [];
    const markers: CityMapMarker[] = [{
      id: `stadium-${city.id}`,
      category: 'stadium',
      name: city.stadiumName,
      lat: city.lat,
      lon: city.lon,
      imageUrl: city.imageUrl,
      detail: city.stadiumCapacity ? `${city.stadiumCapacity}` : null,
      detailUrl: null,
    }];
    for (const place of this.places()) {
      if (place.lat === null || place.lon === null) continue;
      markers.push({
        id: `place-${place.id}`,
        category: place.type === 'FAN_ZONE' ? 'fan-zone' : place.type === 'EVENT' ? 'event' : 'attraction',
        name: place.name,
        lat: place.lat,
        lon: place.lon,
        imageUrl: place.imageUrl,
        detail: place.address,
        detailUrl: null,
      });
    }
    for (const item of this.transport()) {
      if (item.lat === null || item.lon === null) continue;
      markers.push({
        id: `transport-${item.id}`,
        category: 'transport',
        name: item.name,
        lat: item.lat,
        lon: item.lon,
        imageUrl: null,
        detail: item.description,
        detailUrl: null,
      });
    }
    for (const item of this.hotels()) {
      if (item.lat === null || item.lon === null) continue;
      markers.push({
        id: `hotel-${item.id}`,
        category: 'hotel',
        name: item.name,
        lat: item.lat,
        lon: item.lon,
        imageUrl: item.imageUrl,
        detail: item.address,
        detailUrl: null,
      });
    }
    for (const item of this.restaurants()) {
      if (item.lat === null || item.lon === null) continue;
      markers.push({
        id: `restaurant-${item.id}`,
        category: 'restaurant',
        name: item.name,
        lat: item.lat,
        lon: item.lon,
        imageUrl: item.imageUrl,
        detail: item.address,
        detailUrl: null,
      });
    }
    return markers;
  });

  readonly filteredMarkers = computed(() => {
    const category = this.activeCategory();
    return this.mapMarkers().filter((marker) => category === 'all' || marker.category === category);
  });

  readonly selectedMarker = computed(() => {
    const id = this.selectedMarkerId();
    return id ? this.filteredMarkers().find((marker) => marker.id === id) ?? null : null;
  });

  setCategory(category: string): void {
    this.activeCategory.set(category);
    this.selectedMarkerId.set(null);
  }

  selectMarker(marker: CityMapMarker): void {
    this.selectedMarkerId.set(marker.id);
  }

  markerPosition(marker: CityMapMarker): { left: string; top: string } {
    const markers = this.mapMarkers();
    const lats = markers.map((item) => item.lat);
    const lons = markers.map((item) => item.lon);
    const minLat = Math.min(...lats);
    const maxLat = Math.max(...lats);
    const minLon = Math.min(...lons);
    const maxLon = Math.max(...lons);
    const latRange = maxLat - minLat || 1;
    const lonRange = maxLon - minLon || 1;
    return {
      left: `${((marker.lon - minLon) / lonRange) * 80 + 10}%`,
      top: `${((maxLat - marker.lat) / latRange) * 80 + 10}%`,
    };
  }

  private catalogUrl(baseUrl: string): { url: string; queryParams: { cityId: string } } | null {
    const city = this.city();
    return city ? { url: baseUrl, queryParams: { cityId: city.id } } : null;
  }
}
