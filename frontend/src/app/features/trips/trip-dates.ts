/**
 * Formats an ISO date (`YYYY-MM-DD`) for display. Noon is used so that the local
 * time zone can never shift it to the previous or next day.
 */
export function formatTripDate(isoDate: string, locale: string): string {
  return new Intl.DateTimeFormat(locale, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(`${isoDate}T12:00:00`));
}

/** Date range of a trip; a one-day trip shows a single date. */
export function formatTripRange(startDate: string, endDate: string, locale: string): string {
  return startDate === endDate
    ? formatTripDate(startDate, locale)
    : `${formatTripDate(startDate, locale)} – ${formatTripDate(endDate, locale)}`;
}

/** Date of an item, followed by `HH:mm` when it has a time. */
export function formatTripDateAndTime(date: string, time: string | null, locale: string): string {
  const day = formatTripDate(date, locale);
  return time ? `${day} · ${time.slice(0, 5)}` : day;
}
