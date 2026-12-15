/** Author and licence of a photo; both must be shown next to it (Creative Commons). */
export interface PhotoCredit {
  author: string;
  license: string;
  sourceUrl: string;
}

export interface CityPhoto {
  src: string;
  /** Null for older photos whose origin the team still has to confirm. */
  credit: PhotoCredit | null;
}

const CITY_IMAGES = '/assets/images/cities';

function commons(file: string, author: string, license: string, page: string): CityPhoto {
  return {
    src: `${CITY_IMAGES}/${file}`,
    credit: { author, license, sourceUrl: `https://commons.wikimedia.org/wiki/File:${encodeURIComponent(page)}` },
  };
}

function uncredited(file: string): CityPhoto {
  return { src: `${CITY_IMAGES}/${file}`, credit: null };
}

export const CASABLANCA_SKYLINE = commons(
  'casablanca-skyline.webp', 'SpreeTom', 'CC BY-SA 4.0', 'Sunrise_in_Casablanca_with_Hassan_II_Mosque.jpg',
);
export const MARRAKECH_KOUTOUBIA = commons(
  'marrakech-koutoubia.webp', 'Jorge Franganillo', 'CC BY 2.0', 'Marrakech_Koutoubia_Mosque_(54273634927).jpg',
);
export const TANGIER_PORT = commons(
  'tangier-port.webp', 'Fatima ezzahra el bouabi', 'CC BY 4.0', 'Tangier_port.jpg',
);

/** Local photographs per city slug; the primary city image remains API-driven. */
export const CITY_PHOTO_GALLERY: Readonly<Record<string, readonly CityPhoto[]>> = {
  agadir: [uncredited('agadir.jpeg')],
  casablanca: [
    CASABLANCA_SKYLINE,
    commons('casablanca-old-medina.webp', 'elmadani', 'CC BY-SA 4.0', 'Casablanca_morocco.jpg'),
  ],
  fes: [uncredited('fes.jpeg'), uncredited('fes1.jpeg'), uncredited('fez.jpg')],
  marrakech: [
    commons('marrakech-jemaa-el-fnaa.webp', 'Herokk', 'CC BY-SA 4.0', 'Jemaa_el-Fnaa_Marrakech_at_sunset.jpg'),
    MARRAKECH_KOUTOUBIA,
    uncredited('marakech.jpg'),
  ],
  rabat: [uncredited('rabat1.jpeg'), uncredited('rabat.jpg')],
  tangier: [TANGIER_PORT, uncredited('tangier1.jpeg')],
};
