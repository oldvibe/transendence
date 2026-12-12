/**
 * ============================================================================
 * Mini Documentation — trips-api.service.ts
 * ============================================================================
 * Purpose:
 *   Single gateway for all HTTP requests made by the Trips feature.
 *   Uses the shared `ApiClient` service, which automatically attaches the
 *   `Accept-Language` header based on the user's selected language.
 *
 * Endpoints Wrapped:
 *   - GET    /api/v1/trips                        -> list()
 *   - GET    /api/v1/trips/:tripId                -> get()
 *   - POST   /api/v1/trips                        -> create()
 *   - PATCH  /api/v1/trips/:tripId                -> update()
 *   - DELETE /api/v1/trips/:tripId                -> delete()
 *   - POST   /api/v1/trips/:tripId/items          -> addItem()
 *   - PATCH  /api/v1/trips/:tripId/items/:itemId  -> updateItem()
 *   - DELETE /api/v1/trips/:tripId/items/:itemId  -> deleteItem()
 *   - GET    /api/v1/{matches|hotels|restaurants|places} -> choices()
 * ============================================================================
 */

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiClient } from '@/core/api/client/api-client.service';
import { PageResponse } from '@/shared/models/page-response';
import {
  CatalogChoice,
  CatalogItemType,
  TripDetail,
  TripItemPayload,
  TripItemUpdatePayload,
  TripPayload,
  TripSummary,
} from './models/trip.model';

/** Base API path for all trip endpoints. */
const TRIPS_ENDPOINT = '/api/v1/trips';

/**
 * Maps each catalog item type to the backend endpoint where its options live.
 * Notes (`'NOTE'`) are not in this map because they are free text, not catalog items.
 */
const CHOICE_ENDPOINTS: Record<CatalogItemType, string> = {
  MATCH: '/api/v1/matches',
  HOTEL: '/api/v1/hotels',
  RESTAURANT: '/api/v1/restaurants',
  PLACE: '/api/v1/places',
};

@Injectable({ providedIn: 'root' })
export class TripsApi {
  // Inject the app's central HTTP wrapper (handles base URL and Accept-Language header).
  private readonly api = inject(ApiClient);

  /** Fetch one page of the user's trips (`page` starts at 0). */
  list(page: number, size: number): Observable<PageResponse<TripSummary>> {
    return this.api.get<PageResponse<TripSummary>>(TRIPS_ENDPOINT, { page, size });
  }

  /** Fetch the full details (including all days and items) for one trip. */
  get(tripId: string): Observable<TripDetail> {
    // encodeURIComponent prevents special characters in IDs from breaking the URL path.
    const url = `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`;
    return this.api.get<TripDetail>(url);
  }

  /** Create a new trip and return the created trip detail. */
  create(payload: TripPayload): Observable<TripDetail> {
    return this.api.post<TripDetail>(TRIPS_ENDPOINT, payload);
  }

  /** Update an existing trip's title, city, or dates. */
  update(tripId: string, payload: TripPayload): Observable<TripDetail> {
    const url = `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`;
    return this.api.patch<TripDetail>(url, payload);
  }

  /** Permanently delete a trip. */
  delete(tripId: string): Observable<void> {
    const url = `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}`;
    return this.api.delete<void>(url);
  }

  /** Add a new item (note, match, hotel, restaurant, or place) to a trip. */
  addItem(tripId: string, payload: TripItemPayload): Observable<unknown> {
    const url = `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items`;
    return this.api.post(url, payload);
  }

  /** Update an item's date, time, note, or position within its day. */
  updateItem(tripId: string, itemId: string, payload: TripItemUpdatePayload): Observable<unknown> {
    const url = `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items/${encodeURIComponent(itemId)}`;
    return this.api.patch(url, payload);
  }

  /** Remove an item from a trip. */
  deleteItem(tripId: string, itemId: string): Observable<void> {
    const url = `${TRIPS_ENDPOINT}/${encodeURIComponent(tripId)}/items/${encodeURIComponent(itemId)}`;
    return this.api.delete<void>(url);
  }

  /**
   * Load paginated catalog choices for a given item type and city.
   * Example: choices('HOTEL', 'city-1', 0) -> GET /api/v1/hotels?cityId=city-1&page=0&size=20
   */
  choices(type: CatalogItemType, cityId: string, page: number, size = 20): Observable<PageResponse<CatalogChoice>> {
    const endpoint = CHOICE_ENDPOINTS[type];
    return this.api.get<PageResponse<CatalogChoice>>(endpoint, { cityId, page, size });
  }
}
