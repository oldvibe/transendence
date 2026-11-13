
export interface City {
  id: string;
  name: string;               // translated
  slug: string;
  stadiumName: string;        // translated, single source for stadium names
  stadiumCapacity: number | null;
  lat: number;
  lon: number;
  imageUrl: string | null;    // path starting with a slash
  isWorldCupHost: boolean;
}

export interface CityDetail extends City {
  description: string | null; // translated
}


function generateRandomCity(): City {
  const randomId = Math.floor(Math.random() * 1000).toString();

  return {
    id: randomId,
    name: `City ${randomId}`,
    slug: `city-${randomId}`,
    stadiumName: `Stadium ${randomId}`,
    stadiumCapacity: Math.floor(Math.random() * 50000),
    lat: parseFloat((Math.random() * 180 - 90).toFixed(6)),
    lon: parseFloat((Math.random() * 360 - 180).toFixed(6)),
    imageUrl: 'https://via.placeholder.com/150',
    isWorldCupHost: Math.random() < 0.5,
  };
}

export function generateRandomCities(count: number): City[] {
  return Array.from({ length: count }, generateRandomCity);
}
