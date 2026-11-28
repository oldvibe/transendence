
import { Injectable, inject } from '@angular/core';
import { City } from './city.model';
import { ApiClient } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import { API_CONFIG } from '@/core/api/api.config';
import {  LanguageService } from '@/core/services/language.service';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs/internal/operators/switchMap';
import { map } from 'rxjs/internal/operators/map';
import { catchError } from 'rxjs/internal/operators/catchError';
import { of } from 'rxjs';

const CITIES_ENDPOINT = API_CONFIG.BASE_URL + API_CONFIG.CITIES;

@Injectable({
  providedIn: 'root'
})
export class CitiesService {
	private readonly apiClient = inject(ApiClient);
	private readonly lang = toObservable(inject(LanguageService).locale);
  
	readonly cities = toSignal(
	this.lang.pipe(
		switchMap(() =>
		this.apiClient.get<PageResponse<City>>(CITIES_ENDPOINT, { page: 0, size: 10 }).pipe(
			map((response) => (console.log(response), true) && response.content),
			catchError((error) => {
			console.error('Error fetching cities:', error);
			return of([] as City[]);
			})
		)
		)
	),
		{ initialValue: [] as City[] }
	);

}
