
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

export function formatTripRange(startDate: string, endDate: string, locale: string): string {
  if (startDate === endDate) {
    return formatTripDate(startDate, locale);
  }
  return `${formatTripDate(startDate, locale)} – ${formatTripDate(endDate, locale)}`;
}

export function formatTripDateAndTime(date: string, time: string | null, locale: string): string {
  const day = formatTripDate(date, locale);
  if (!time) {
    return day;
  }
  return `${day} · ${time.slice(0, 5)}`;
}

const MAX_DAYS_AFTER_START = 7;

/** Today's date in Morocco (`YYYY-MM-DD`), the time zone the backend also uses. */
export function todayInMorocco(): string {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Africa/Casablanca',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(new Date());
}

export function latestTripEnd(startDate: string): string | null {
  const date = new Date(`${startDate}T00:00:00Z`);
  if (Number.isNaN(date.getTime())) {
    return null;
  }
  date.setUTCDate(date.getUTCDate() + MAX_DAYS_AFTER_START);
  return date.toISOString().slice(0, 10);
}
