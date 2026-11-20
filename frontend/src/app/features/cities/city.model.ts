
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
}
