/**
 * Google Maps link that drops a pin on a position. It is a plain URL, so it needs no API key.
 * Returns null when the position is unknown, so no link points to a made-up place.
 */
export function googleMapsUrl(lat: number | null | undefined, lon: number | null | undefined): string | null {
  if (lat == null || lon == null) return null;
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${lat},${lon}`)}`;
}
