
import { Injectable, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, combineLatest, map, of, switchMap } from 'rxjs';
import { ApiClient } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { City, CityDetail, CityHotel, CityPlace, CityRestaurant, CityTransport } from './city.model';

const CITIES_ENDPOINT = API_CONFIG.BASE_URL + API_CONFIG.CITIES;

@Injectable({
  providedIn: 'root'
})
export class CitiesService {
  private readonly apiClient = inject(ApiClient);
  private readonly language = inject(LanguageService);

  /** Distinguishes an in-flight request and a failed one from an empty result. */
  readonly loadState = signal<'loading' | 'loaded' | 'error'>('loading');

  private readonly reloadTrigger = signal(0);

  readonly cities = toSignal(
    combineLatest([toObservable(this.language.locale), toObservable(this.reloadTrigger)]).pipe(
      switchMap(() => {
        this.loadState.set('loading');
        return this.apiClient.get<PageResponse<City>>(CITIES_ENDPOINT, { page: 0, size: 10 }).pipe(
          map((response) => {
            this.loadState.set('loaded');
            return response.content;
          }),
          catchError((error) => {
            console.error('Error fetching cities:', error);
            this.loadState.set('error');
            return of([] as City[]);
          }),
        );
      }),
    ),
    { initialValue: [] as City[] },
  );

  reload(): void {
    this.reloadTrigger.update((value) => value + 1);
  }

  getDetail(id: string) {
    return this.apiClient.get<CityDetail>(`${CITIES_ENDPOINT}/${encodeURIComponent(id)}`);
  }

  getPlaces(cityId: string) {
    return this.apiClient.get<PageResponse<CityPlace>>(API_CONFIG.BASE_URL + API_CONFIG.PLACES, {
      cityId,
      size: 100,
    });
  }

  getHotels(cityId: string) {
    return this.apiClient.get<PageResponse<CityHotel>>(API_CONFIG.BASE_URL + API_CONFIG.HOTELS, {
      cityId,
      size: 3,
      sort: 'ratingAvg',
    });
  }

  getRestaurants(cityId: string) {
    return this.apiClient.get<PageResponse<CityRestaurant>>(API_CONFIG.BASE_URL + API_CONFIG.RESTAURANTS, {
      cityId,
      size: 3,
      sort: 'ratingAvg',
    });
  }

  getTransport(cityId: string) {
    return this.apiClient.get<PageResponse<CityTransport>>(API_CONFIG.BASE_URL + API_CONFIG.TRANSPORT, {
      cityId,
      size: 100,
    });
  }
}
