/**
 * Small date/time formatting helpers shared by all Trips pages.
 *
 * Uses the browser's built-in `Intl.DateTimeFormat` so dates automatically
 * match the user's selected language (`en`, `fr`, `ar`).
 */

/**
 * Formats an ISO date (`YYYY-MM-DD`) for display.
 * Noon (`T12:00:00`) is appended so local time zones never shift the date
 * backward or forward by one day.
 */
export function formatTripDate(isoDate: string, locale: string): string {
  const formatter = new Intl.DateTimeFormat(locale, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  });
  return formatter.format(new Date(`${isoDate}T12:00:00`));
}

/** Formats a trip's start and end dates; a one-day trip shows only one date. */
export function formatTripRange(startDate: string, endDate: string, locale: string): string {
  if (startDate === endDate) {
    return formatTripDate(startDate, locale);
  }
  return `${formatTripDate(startDate, locale)} – ${formatTripDate(endDate, locale)}`;
}

/** Formats an item's date, followed by `HH:mm` when a time is set. */
export function formatTripDateAndTime(date: string, time: string | null, locale: string): string {
  const day = formatTripDate(date, locale);
  if (!time) {
    return day;
  }
  // Backend times can be `HH:mm:ss`, so `.slice(0, 5)` keeps just `HH:mm`.
  return `${day} · ${time.slice(0, 5)}`;
}
