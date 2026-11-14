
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

const IMAGE_URL = "http://localhost:5500/image";

let id = 1;
function generateRandomCity(): City {
  const randomId = Math.floor(Math.random() * 1000).toString();

  if (id >= 50) {
    id = 1;
  }
  
  const image = `image-${id}.jpg`;
  
  id++;
  return {
    id: randomId,
    name: `City ${randomId}`,
    slug: `city-${randomId}`,
    stadiumName: `Stadium ${randomId}`,
    stadiumCapacity: Math.floor(Math.random() * 50000),
    lat: parseFloat((Math.random() * 180 - 90).toFixed(6)),
    lon: parseFloat((Math.random() * 360 - 180).toFixed(6)),
    imageUrl: IMAGE_URL+`/${image}`,
    isWorldCupHost: Math.random() < 0.5,
  };
}

export function generateRandomCities(count: number): City[] {
  return Array.from({ length: count }, generateRandomCity);
}
