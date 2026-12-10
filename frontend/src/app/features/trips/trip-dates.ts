export function formatTripDate(isoDate: string, locale: string): string {
  return new Intl.DateTimeFormat(locale, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(`${isoDate}T12:00:00`));
}

export function formatTripRange(startDate: string, endDate: string, locale: string): string {
  return startDate === endDate
    ? formatTripDate(startDate, locale)
    : `${formatTripDate(startDate, locale)} – ${formatTripDate(endDate, locale)}`;
}

export function formatTripDateAndTime(date: string, time: string | null, locale: string): string {
  const day = formatTripDate(date, locale);
  return time ? `${day} · ${time.slice(0, 5)}` : day;
}
