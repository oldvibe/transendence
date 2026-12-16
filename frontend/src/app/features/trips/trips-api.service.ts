/**
 * HTTP service for the signed-in user's trips and itinerary items.
 *
 * Wraps `ApiClient` so components do not need to hardcode API paths or URL-encode IDs.
 */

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

/** Maps each non-note item category to the catalog endpoint used to pick options. */
const CHOICE_ENDPOINTS: Record<Exclude<ItemType, 'NOTE'>, string> = {
  MATCH: '/api/v1/matches',
  HOTEL: '/api/v1/hotels',
  RESTAURANT: '/api/v1/restaurants',
  PLACE: '/api/v1/places',
};

@Injectable({ providedIn: 'root' })
export class TripsApi {
  private readonly api = inject(ApiClient);

  /** Fetches one paginated page of the user's trip summaries. */
  list(page: number, size: number): Observable<PageResponse<TripSummary>> {
    return this.api.get<PageResponse<TripSummary>>(TRIPS_ENDPOINT, { page, size });
  }

  /** Fetches the full day-by-day trip; the API returns 404 if it does not exist or belongs to someone else. */
  get(tripId: string): Observable<TripDetail> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.get<TripDetail>(`${TRIPS_ENDPOINT}/${safeTripId}`);
  }

  /** Creates a new empty trip and returns its full detail object. */
  create(payload: TripPayload): Observable<TripDetail> {
    return this.api.post<TripDetail>(TRIPS_ENDPOINT, payload);
  }

  /** Updates a trip's title or dates; the API rejects dates that would cut off saved items. */
  update(tripId: string, payload: TripUpdatePayload): Observable<TripDetail> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.patch<TripDetail>(`${TRIPS_ENDPOINT}/${safeTripId}`, payload);
  }

  /** Deletes a trip along with all of its items. */
  delete(tripId: string): Observable<void> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.delete<void>(`${TRIPS_ENDPOINT}/${safeTripId}`);
  }

  /** Appends a new item to the end of the chosen day in a trip. */
  addItem(tripId: string, payload: TripItemPayload): Observable<unknown> {
    const safeTripId = encodeURIComponent(tripId);
    return this.api.post(`${TRIPS_ENDPOINT}/${safeTripId}/items`, payload);
  }

  /** Updates only the sent fields of an item; sending `null` clears `time` or `note`. */
  updateItem(
    tripId: string,
    itemId: string,
    payload: Partial<TripItemPayload> & { position?: number },
  ): Observable<unknown> {
    const safeTripId = encodeURIComponent(tripId);
    const safeItemId = encodeURIComponent(itemId);
    return this.api.patch(`${TRIPS_ENDPOINT}/${safeTripId}/items/${safeItemId}`, payload);
  }

  /** Deletes a single item; the API automatically renumbers the remaining items on that day. */
  deleteItem(tripId: string, itemId: string): Observable<void> {
    const safeTripId = encodeURIComponent(tripId);
    const safeItemId = encodeURIComponent(itemId);
    return this.api.delete<void>(`${TRIPS_ENDPOINT}/${safeTripId}/items/${safeItemId}`);
  }

  /** Fetches one page of matches, hotels, restaurants, or places for the trip's city. */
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
