export type ItemType = 'NOTE' | 'MATCH' | 'HOTEL' | 'RESTAURANT' | 'PLACE';

export interface NextMatch {
  id: string;
  homeTeam: string;
  awayTeam: string;
  kickoffAt: string;
  stadiumName: string;
}

export interface TripSummary {
  id: string;
  title: string;
  cityId: string;
  cityName: string;
  startDate: string;
  endDate: string;
  nextMatch: NextMatch | null;
  hotelName: string | null;
  itemCount: number;
}

export interface TripItem {
  id: string;
  type: ItemType;
  refId: string | null;
  title: string;
  subtitle: string | null;
  imageUrl: string | null;
  placeType: string | null;
  date: string;
  time: string | null;
  position: number;
  note: string | null;
}

export interface TripDay {
  date: string;
  items: TripItem[];
}

export interface TripDetail {
  id: string;
  title: string;
  cityId: string;
  cityName: string;
  startDate: string;
  endDate: string;
  days: TripDay[];
  updatedAt: string;
}

export interface TripPayload {
  title: string;
  cityId: string;
  startDate: string;
  endDate: string;
}

/** A trip keeps its city: its saved items belong to that city. */
export type TripUpdatePayload = Omit<TripPayload, 'cityId'>;

export interface TripItemPayload {
  type: ItemType;
  date: string;
  time?: string | null;
  note?: string | null;
  refId?: string | null;
}

export interface CatalogChoice {
  id: string;
  name?: string;
  homeTeam?: { name: string } | null;
  awayTeam?: { name: string } | null;
}

export const ITEM_TYPES: readonly ItemType[] = ['NOTE', 'MATCH', 'HOTEL', 'RESTAURANT', 'PLACE'];
