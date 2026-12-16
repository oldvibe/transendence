/** Author and licence of a photo; both must be shown next to it (Creative Commons). */
export interface PhotoCredit {
  author: string;
  license: string;
  sourceUrl: string;
}

export interface CityPhoto {
  src: string;
  credit: PhotoCredit;
}

const IMAGES = '/assets/images';

function commons(file: string, author: string, license: string, page: string): CityPhoto {
  return {
    src: `${IMAGES}/${file}`,
    credit: { author, license, sourceUrl: `https://commons.wikimedia.org/wiki/File:${encodeURIComponent(page)}` },
  };
}

/** The stadium in Rabat, shown on the home page and next to the sign-in forms. */
export const STADIUM_PHOTO = commons(
  'hero/stadium-moulay-abdellah.webp', 'Reda Benkhadra', 'CC BY-SA 4.0', 'Moulay_Abdellah_Stadium.jpg',
);
export const CASABLANCA_SKYLINE = commons(
  'cities/casablanca-skyline.webp', 'SpreeTom', 'CC BY-SA 4.0', 'Sunrise_in_Casablanca_with_Hassan_II_Mosque.jpg',
);
export const MARRAKECH_KOUTOUBIA = commons(
  'cities/marrakech-koutoubia.webp', 'Jorge Franganillo', 'CC BY 2.0', 'Marrakech_Koutoubia_Mosque_(54273634927).jpg',
);
export const TANGIER_PORT = commons(
  'cities/tangier-port.webp', 'Fatima ezzahra el bouabi', 'CC BY 4.0', 'Tangier_port.jpg',
);

/** Local photographs per city slug; the primary city image remains API-driven. */
export const CITY_PHOTO_GALLERY: Readonly<Record<string, readonly CityPhoto[]>> = {
  agadir: [
    commons('cities/agadir-port.webp', 'Abdeaitali', 'CC BY-SA 4.0', 'Port_of_Agadir_from_Kasbah_of_Agadir_Oufella.jpg'),
  ],
  casablanca: [
    CASABLANCA_SKYLINE,
    commons('cities/casablanca-old-medina.webp', 'elmadani', 'CC BY-SA 4.0', 'Casablanca_morocco.jpg'),
  ],
  fes: [
    commons('cities/fes-chouara-tannery.webp', 'Jorge Franganillo', 'CC BY 2.0', 'Fez_Chouara_Tannery_(54239949701).jpg'),
    commons('cities/fes-bab-bou-jeloud.webp', 'Yair Haklai', 'CC BY-SA 4.0', 'Bab_Bou_Jeloud-Fez.jpg'),
  ],
  marrakech: [
    commons('cities/marrakech-jemaa-el-fnaa.webp', 'Herokk', 'CC BY-SA 4.0', 'Jemaa_el-Fnaa_Marrakech_at_sunset.jpg'),
    MARRAKECH_KOUTOUBIA,
    commons('cities/marrakech-bahia-palace.webp', 'Val Traveler', 'CC BY-SA 4.0', 'Bahia_Palace_large_court.jpg'),
  ],
  rabat: [
    commons('cities/rabat-hassan-tower.webp', 'IssamBarhoumi', 'CC BY-SA 4.0', 'Hassan_Tower_3.jpg'),
    commons('cities/rabat-kasbah-udayas.webp', 'Aemazy', 'CC BY-SA 4.0', 'Kasbah_of_the_Udayas,_Rabat_-_panoramic_view.jpg'),
  ],
  tangier: [
    TANGIER_PORT,
    commons('cities/tangier-bay.webp', 'Herbert wie', 'CC BY-SA 4.0', 'Panorama_Tanger_Bay_Tangier_Marokko.jpg'),
  ],
};
