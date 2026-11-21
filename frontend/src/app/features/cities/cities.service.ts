
import { Injectable, inject } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, of, switchMap } from 'rxjs';
import { ApiClient } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { City, CityDetail } from './city.model';

const CITIES_ENDPOINT = API_CONFIG.BASE_URL + API_CONFIG.CITIES;

@Injectable({
  providedIn: 'root'
})
export class CitiesService {
  private readonly apiClient = inject(ApiClient);
  private readonly language = inject(LanguageService);

  readonly cities = toSignal(
    toObservable(this.language.locale).pipe(
      switchMap(() =>
        this.apiClient.get<PageResponse<City>>(CITIES_ENDPOINT, { page: 0, size: 10 }).pipe(
          map((response) => response.content),
          catchError((error) => {
            console.error('Error fetching cities:', error);
            return of([] as City[]);
          }),
        ),
      ),
    ),
    { initialValue: [] as City[] },
  );

  getDetail(id: string) {
    return this.apiClient.get<CityDetail>(`${CITIES_ENDPOINT}/${encodeURIComponent(id)}`);
  }
}
