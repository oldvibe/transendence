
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
  TripUpdatePayload,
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
    const safeTripId = encodeURIComponent(tripId);
    return this.api.get<TripDetail>(`${TRIPS_ENDPOINT}/${safeTripId}`);
  }

  create(payload: TripPayload): Observable<TripDetail> {
    return this.api.post<TripDetail>(TRIPS_ENDPOINT, payload);
  }

  update(tripId: string, payload: TripUpdatePayload): Observable<TripDetail> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.patch<TripDetail>(`${TRIPS_ENDPOINT}/${safeTripId}`, payload);
  }

  delete(tripId: string): Observable<void> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.delete<void>(`${TRIPS_ENDPOINT}/${safeTripId}`);
  }

  addItem(tripId: string, payload: TripItemPayload): Observable<unknown> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.post(`${TRIPS_ENDPOINT}/${safeTripId}/items`, payload);
  }

  updateItem(
    tripId: string,
    itemId: string,
    payload: Partial<TripItemPayload> & { position?: number },
  ): Observable<unknown> {
    const safeTripId = encodeURIComponent(tripId);
    const safeItemId = encodeURIComponent(itemId);
    return this.api.patch(`${TRIPS_ENDPOINT}/${safeTripId}/items/${safeItemId}`, payload);
  }

  deleteItem(tripId: string, itemId: string): Observable<void> {
    const safeTripId = encodeURIComponent(tripId);
    const safeItemId = encodeURIComponent(itemId);
    return this.api.delete<void>(`${TRIPS_ENDPOINT}/${safeTripId}/items/${safeItemId}`);
  }

  choices(
    type: Exclude<ItemType, 'NOTE'>,
    cityId: string,
    page: number,
    size = 20,
  ): Observable<PageResponse<CatalogChoice>> {
    return this.api.get<PageResponse<CatalogChoice>>(CHOICE_ENDPOINTS[type], {
      cityId,
      page,
      size,
    });
  }
}
