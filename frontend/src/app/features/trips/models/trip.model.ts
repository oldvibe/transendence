/**
 * TypeScript models (data shapes) for the Trips feature.
 *
 * These interfaces describe what the backend `/api/v1/trips` endpoints return
 * and what payloads the frontend sends when creating or updating trips and items.
 */

/** Category of an activity or note inside a trip itinerary. */
export type ItemType = 'NOTE' | 'MATCH' | 'HOTEL' | 'RESTAURANT' | 'PLACE';

/** Summary of the next upcoming match included inside a `TripSummary` card. */
export interface NextMatch {
  /** Match ID. */
  id: string;
  /** Name of the home national team. */
  homeTeam: string;
  /** Name of the away national team. */
  awayTeam: string;
  /** ISO date-time string for kickoff. */
  kickoffAt: string;
  /** Stadium where the match is played. */
  stadiumName: string;
}

/** Compact trip information shown on the Trips list page cards. */
export interface TripSummary {
  /** Unique trip ID. */
  id: string;
  /** User-chosen title (e.g. "Casablanca group stage"). */
  title: string;
  /** Host city ID. */
  cityId: string;
  /** Host city display name. */
  cityName: string;
  /** Trip start date (`YYYY-MM-DD`). */
  startDate: string;
  /** Trip end date (`YYYY-MM-DD`). */
  endDate: string;
  /** Next saved match on this trip, or `null` if none. */
  nextMatch: NextMatch | null;
  /** Saved hotel name, or `null` if none. */
  hotelName: string | null;
  /** Total number of planned items across all days. */
  itemCount: number;
}

/** A single planned activity, booking, match, or personal note on a trip day. */
export interface TripItem {
  /** Unique trip item ID. */
  id: string;
  /** Type of item (note, match, hotel, restaurant, or place). */
  type: ItemType;
  /** ID of the linked catalog item (match/hotel/restaurant/place), or `null` for a note. */
  refId: string | null;
  /** Main heading shown on the timeline card. */
  title: string;
  /** Secondary text (such as an address or stadium), or `null`. */
  subtitle: string | null;
  /** Optional photo URL for places/hotels/restaurants. */
  imageUrl: string | null;
  /** Sub-category label for places, or `null`. */
  placeType: string | null;
  /** Scheduled date (`YYYY-MM-DD`). */
  date: string;
  /** Optional scheduled time (`HH:mm` or `HH:mm:ss`), or `null`. */
  time: string | null;
  /** Zero-based order within that day's items. */
  position: number;
  /** Optional user note text, or `null`. */
  note: string | null;
}

/** One calendar day of a trip containing all items scheduled on that date. */
export interface TripDay {
  /** Calendar date (`YYYY-MM-DD`). */
  date: string;
  /** Ordered items scheduled for this day. */
  items: TripItem[];
}

/** Full trip itinerary returned by `GET /api/v1/trips/:id`. */
export interface TripDetail {
  /** Unique trip ID. */
  id: string;
  /** Trip title. */
  title: string;
  /** Host city ID. */
  cityId: string;
  /** Host city name. */
  cityName: string;
  /** Start date (`YYYY-MM-DD`). */
  startDate: string;
  /** End date (`YYYY-MM-DD`). */
  endDate: string;
  /** Day-by-day breakdown of scheduled items. */
  days: TripDay[];
  /** ISO timestamp of the last edit. */
  updatedAt: string;
}

/** Request body sent when creating or editing a trip. */
export interface TripPayload {
  /** Trip title. */
  title: string;
  /** Host city ID. */
  cityId: string;
  /** Start date (`YYYY-MM-DD`). */
  startDate: string;
  /** End date (`YYYY-MM-DD`). */
  endDate: string;
}

/** A trip keeps its city: its saved items belong to that city. */
export type TripUpdatePayload = Omit<TripPayload, 'cityId'>;

/** Request body sent when adding or updating a trip item. */
export interface TripItemPayload {
  /** Category of the item. */
  type: ItemType;
  /** Calendar date (`YYYY-MM-DD`) within the trip's range. */
  date: string;
  /** Optional time (`HH:mm`), or `null` to clear it. */
  time?: string | null;
  /** Optional note text, or `null` to clear it. */
  note?: string | null;
  /** Linked catalog item ID, or `null` for `NOTE`. */
  refId?: string | null;
}

/** Option item returned by `/api/v1/matches`, `/hotels`, `/restaurants`, or `/places`. */
export interface CatalogChoice {
  /** Unique ID of the match/hotel/restaurant/place. */
  id: string;
  /** Name for hotels, restaurants, and places. */
  name?: string;
  /** Home team (present on matches). */
  homeTeam?: { name: string } | null;
  /** Away team (present on matches). */
  awayTeam?: { name: string } | null;
}

/** All available item categories shown in the "Add item" type dropdown. */
export const ITEM_TYPES: readonly ItemType[] = ['NOTE', 'MATCH', 'HOTEL', 'RESTAURANT', 'PLACE'];
