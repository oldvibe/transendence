
export interface City {
  id: string;
  name: string;
  slug: string;
  stadiumName: string;
  stadiumCapacity: number | null;
  matchCount: number;
  lat: number;
  lon: number;
  imageUrl: string | null;
}

export interface CityDetail extends City {
  description: string | null;
  /** Position of the stadium itself; `lat`/`lon` are the city centre. */
  stadiumLat: number | null;
  stadiumLon: number | null;
  stadiumStatus: 'OPERATIONAL' | 'UNDER_CONSTRUCTION' | null;
}

export interface CityPlace {
  id: string;
  cityId: string;
  type: 'ATTRACTION' | 'FAN_ZONE' | 'EVENT' | 'STATION';
  name: string;
  address: string | null;
  lat: number | null;
  lon: number | null;
  startsAt: string | null;
  endsAt: string | null;
  imageUrl: string | null;
}

export interface CityHotel {
  id: string;
  cityId: string;
  name: string;
  type: string;
  stars: number | null;
  pricePerNight: number | null;
  ratingAvg: number | null;
  ratingCount: number | null;
  address: string | null;
  lat: number | null;
  lon: number | null;
  distanceToStadiumKm: number | null;
  distanceToTransportKm: number | null;
  imageUrl: string | null;
}

export interface CityRestaurant {
  id: string;
  cityId: string;
  name: string;
  cuisine: string;
  priceRange: string | null;
  ratingAvg: number | null;
  ratingCount: number | null;
  address: string | null;
  lat: number | null;
  lon: number | null;
  distanceToStadiumKm: number | null;
  imageUrl: string | null;
}

export interface CityTransport {
  id: string;
  cityId: string;
  mode: string;
  name: string;
  description: string | null;
  price: number | null;
  lat: number | null;
  lon: number | null;
}
