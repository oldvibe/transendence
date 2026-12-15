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

/** HTTP client for the signed-in user's trips and their items. */
@Injectable({ providedIn: 'root' })
export class TripsApi {
  private readonly api = inject(ApiClient);

  /** One page of trip summaries. */
  list(page: number, size: number): Observable<PageResponse<TripSummary>> {
    return this.api.get<PageResponse<TripSummary>>(TRIPS_ENDPOINT, { page, size });
  }

  /** Full day-by-day trip; the API answers 404 when it belongs to another user. */
  get(tripId: string): Observable<TripDetail> {
    return this.api.get<TripDetail>(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`);
  }

  /** Creates an empty trip and returns it. */
  create(payload: TripPayload): Observable<TripDetail> {
    return this.api.post<TripDetail>(TRIPS_ENDPOINT, payload);
  }

  /** Updates title and dates; the API rejects dates that would exclude a saved item. */
  update(tripId: string, payload: TripUpdatePayload): Observable<TripDetail> {
    return this.api.patch<TripDetail>(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`, payload);
  }

  /** Deletes a trip with all its items. */
  delete(tripId: string): Observable<void> {
    return this.api.delete<void>(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`);
  }

  /** Adds an item at the end of its day. */
  addItem(tripId: string, payload: TripItemPayload): Observable<unknown> {
    return this.api.post(`${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items`, payload);
  }

  /** Changes only the fields sent; an explicit null clears `time` or `note`. */
  updateItem(tripId: string, itemId: string, payload: Partial<TripItemPayload> & { position?: number }): Observable<unknown> {
    return this.api.patch(
      `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items/${encodeURIComponent(itemId)}`,
      payload,
    );
  }

  /** Removes one item; the API renumbers the rest of that day. */
  deleteItem(tripId: string, itemId: string): Observable<void> {
    return this.api.delete<void>(
      `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items/${encodeURIComponent(itemId)}`,
    );
  }

  /** One page of the trip city's matches, hotels, restaurants or places to pick from. */
  choices(type: Exclude<ItemType, 'NOTE'>, cityId: string, page: number, size = 20): Observable<PageResponse<CatalogChoice>> {
    return this.api.get<PageResponse<CatalogChoice>>(CHOICE_ENDPOINTS[type], { cityId, page, size });
  }
}
