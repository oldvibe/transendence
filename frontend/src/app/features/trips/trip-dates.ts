/**
 * ============================================================================
 * Mini Documentation — trip-dates.ts
 * ============================================================================
 * Purpose:
 *   Small formatting helpers that turn backend ISO date/time strings
 *   (like "2030-06-14" or "16:30:00") into readable localized text
 *   using the browser's built-in `Intl.DateTimeFormat`.
 *
 * Used By:
 *   - `Trips` (list cards)
 *   - `TripDetail` (header range, day headings, item timestamps)
 *   - `TripItemForm` (trip date range subtitle)
 * ============================================================================
 */

/**
 * Formats a single ISO date string (YYYY-MM-DD) into a localized readable date.
 * Example (en): "2030-06-14" -> "Jun 14, 2030"
 */
export function formatTripDate(isoDate: string, locale: string): string {
  // Why `T12:00:00`?
  // `new Date("2030-06-14")` is parsed as midnight UTC. In timezones behind UTC
  // (e.g. UTC-5), local formatting would roll it back to the previous day (Jun 13).
  // Adding noon (`T12:00:00`) makes it parse in local time safely on the right day.
  const dateObj = new Date(`${isoDate}T12:00:00`);

  return new Intl.DateTimeFormat(locale, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(dateObj);
}

/**
 * Formats a trip's start and end dates into a range string.
 * If the trip starts and ends on the same day, returns just that single date.
 */
export function formatTripRange(startDate: string, endDate: string, locale: string): string {
  if (startDate === endDate) {
    return formatTripDate(startDate, locale);
  }

  const start = formatTripDate(startDate, locale);
  const end = formatTripDate(endDate, locale);
  return `${start} – ${end}`;
}

/**
 * Formats an item's date and optional time for display on an itinerary card.
 * Example with time:    "Jun 14, 2030 · 16:30"
 * Example without time: "Jun 14, 2030"
 */
export function formatTripDateAndTime(date: string, time: string | null, locale: string): string {
  const formattedDay = formatTripDate(date, locale);

  if (!time) {
    return formattedDay;
  }

  // `slice(0, 5)` trims seconds if the backend sends "HH:mm:ss" -> "HH:mm".
  const shortTime = time.slice(0, 5);
  return `${formattedDay} · ${shortTime}`;
}
