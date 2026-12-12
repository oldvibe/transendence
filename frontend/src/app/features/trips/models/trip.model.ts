/**
 * ============================================================================
 * Mini Documentation — trip.model.ts
 * ============================================================================
 * Purpose:
 *   Defines all TypeScript types and interfaces used by the Trips feature.
 *   These shapes match the JSON sent to and received from `/api/v1/trips`.
 *
 * Main Groups:
 *   1. Item Types       -> What kinds of items a trip can contain (`ItemType`).
 *   2. Read Models      -> Data returned by the backend (`TripSummary`, `TripDetail`, etc.).
 *   3. Write Payloads   -> Data sent to the backend on create/update (`TripPayload`, etc.).
 *   4. Catalog Choices  -> Minimal item shape returned when picking a match/hotel/etc.
 * ============================================================================
 */

/**
 * Every item saved inside a trip has one of these 5 types:
 * - 'NOTE'       : Free-text personal note written by the user (no linked catalog item).
 * - 'MATCH'      : A football match from the catalog.
 * - 'HOTEL'      : A hotel from the catalog.
 * - 'RESTAURANT' : A restaurant from the catalog.
 * - 'PLACE'      : A city attraction / fan zone / landmark from the catalog.
 */
export type ItemType = 'NOTE' | 'MATCH' | 'HOTEL' | 'RESTAURANT' | 'PLACE';

/**
 * Same as `ItemType`, except without `'NOTE'`.
 * Used when loading selectable items from backend catalog endpoints
 * (because notes are typed by hand and do not come from a catalog).
 */
export type CatalogItemType = 'MATCH' | 'HOTEL' | 'RESTAURANT' | 'PLACE';

/**
 * Ordered list of all item types, used to populate the `<select>` dropdown
 * when adding a new item to a trip.
 */
export const ITEM_TYPES: readonly ItemType[] = ['NOTE', 'MATCH', 'HOTEL', 'RESTAURANT', 'PLACE'];

/**
 * Short preview of the upcoming match saved inside a trip.
 * Returned inside `TripSummary` so the Trips list card can show it
 * without fetching the full itinerary.
 */
export interface NextMatch {
  id: string;
  homeTeam: string;
  awayTeam: string;
  /** ISO date-time string, e.g. "2030-06-15T18:00:00Z". */
  kickoffAt: string;
  stadiumName: string;
}

/**
 * Lightweight summary of a trip, used on the "My Trips" list page (`/trips`).
 */
export interface TripSummary {
  id: string;
  title: string;
  cityId: string;
  /** Localized city name (already translated by the backend based on Accept-Language). */
  cityName: string;
  /** ISO date string (YYYY-MM-DD). */
  startDate: string;
  /** ISO date string (YYYY-MM-DD). */
  endDate: string;
  /** Next match in the trip, or null if no match has been added yet. */
  nextMatch: NextMatch | null;
  /** Hotel name for quick display on the card, or null if none added. */
  hotelName: string | null;
  /** Total number of items saved across all days of the trip. */
  itemCount: number;
}

/**
 * One item inside a trip's day-by-day itinerary.
 */
export interface TripItem {
  id: string;
  type: ItemType;
  /** ID of the linked Match/Hotel/Restaurant/Place, or null when `type === 'NOTE'`. */
  refId: string | null;
  /** Display title (resolved by backend in the active language). */
  title: string;
  /** Secondary info (e.g. street address or stadium), or null. */
  subtitle: string | null;
  imageUrl: string | null;
  /** Optional subtype when `type === 'PLACE'` (e.g. "ATTRACTION", "FAN_ZONE"). */
  placeType: string | null;
  /** Day this item is scheduled on (YYYY-MM-DD). */
  date: string;
  /** Optional time of day (e.g. "16:30" or "16:30:00"), or null. */
  time: string | null;
  /** Order of this item within its day (0, 1, 2...). Used for Move Up / Move Down. */
  position: number;
  /** Optional user note attached to the item. */
  note: string | null;
}

/**
 * One calendar day inside a trip's itinerary, holding its scheduled items.
 * Note: The backend generates one `TripDay` for every date between `startDate` and `endDate`,
 * even if `items` is empty.
 */
export interface TripDay {
  date: string;
  items: TripItem[];
}

/**
 * Full trip object shown on the Trip Detail page (`/trips/:tripId`).
 */
export interface TripDetail {
  id: string;
  title: string;
  cityId: string;
  cityName: string;
  startDate: string;
  endDate: string;
  /** Ordered list of days in the trip range. */
  days: TripDay[];
  /** ISO timestamp of the last modification. */
  updatedAt: string;
}

/**
 * Request body sent when creating (`POST`) or updating (`PATCH`) a trip.
 */
export interface TripPayload {
  title: string;
  cityId: string;
  startDate: string;
  endDate: string;
}

/**
 * Request body sent when adding a new item (`POST /api/v1/trips/:tripId/items`).
 */
export interface TripItemPayload {
  type: ItemType;
  date: string;
  time?: string | null;
  note?: string | null;
  /** Required for MATCH/HOTEL/RESTAURANT/PLACE; null or omitted for NOTE. */
  refId?: string | null;
}

/**
 * Request body sent when editing or reordering an existing item (`PATCH`).
 * All fields are optional — only the changed fields need to be sent.
 */
export interface TripItemUpdatePayload {
  date?: string;
  time?: string | null;
  note?: string | null;
  position?: number;
}

/**
 * Minimal shape for catalog entries (matches, hotels, restaurants, places)
 * shown in the dropdown on the "Add Item" page.
 * - Hotels, restaurants, and places provide `name`.
 * - Matches provide `homeTeam.name` and `awayTeam.name`.
 */
export interface CatalogChoice {
  id: string;
  name?: string;
  homeTeam?: { name: string } | null;
  awayTeam?: { name: string } | null;
}
