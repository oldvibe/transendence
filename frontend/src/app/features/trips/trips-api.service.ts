import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiClient } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import {
  CatalogChoice,
  ItemType,
  TripDetail,
  TripItemPayload,
  TripPayload,
  TripSummary,
} from './models/trip.model';

const TRIPS_ENDPOINT = '/api/v1/trips';
const CHOICE_ENDPOINTS: Record<Exclude<ItemType, 'NOTE'>, string> = {
  MATCH: '/api/v1/matches',
  HOTEL: '/api/v1/hotels',
  RESTAURANT: '/api/v1/restaurants',
  PLACE: '/api/v1/places',
};

@Injectable({ providedIn: 'root' })
export class TripsApi {
  private readonly api = inject(ApiClient);

  list(page: number, size: number): Observable<PageResponse<TripSummary>> {
    return this.api.get<PageResponse<TripSummary>>(TRIPS_ENDPOINT, { page, size });
  }

  get(tripId: string): Observable<TripDetail> {
    return this.api.get<TripDetail>(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`);
  }

  create(payload: TripPayload): Observable<TripDetail> {
    return this.api.post<TripDetail>(TRIPS_ENDPOINT, payload);
  }

  update(tripId: string, payload: TripPayload): Observable<TripDetail> {
    return this.api.patch<TripDetail>(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`, payload);
  }

  delete(tripId: string): Observable<void> {
    return this.api.delete<void>(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`);
  }

  addItem(tripId: string, payload: TripItemPayload): Observable<unknown> {
    return this.api.post(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items`, payload);
  }

  updateItem(tripId: string, itemId: string, payload: Partial<TripItemPayload> & { position?: number }): Observable<unknown> {
    return this.api.patch(
      `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items/${encodeURIComponent(itemId)}`,
      payload,
    );
  }

  deleteItem(tripId: string, itemId: string): Observable<void> {
    return this.api.delete<void>(
      `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items/${encodeURIComponent(itemId)}`,
    );
  }

  choices(type: Exclude<ItemType, 'NOTE'>, cityId: string, page: number, size = 20): Observable<PageResponse<CatalogChoice>> {
    return this.api.get<PageResponse<CatalogChoice>>(CHOICE_ENDPOINTS[type], { cityId, page, size });
  }
}
