package ma.wcupatlas.shared.date;

import java.time.LocalDate;

/** Rules for calendar dates received from clients. */
public final class CalendarDates {

	private static final int MAX_YEAR = 9999;

	private CalendarDates() {
	}

	/**
	 * True for years 0001–9999, the range the {@code YYYY-MM-DD} contract can
	 * express. {@link LocalDate} also parses signed years such as
	 * {@code +300000-01-01}, which PostgreSQL rejects (that would be a 500).
	 */
	public static boolean hasFourDigitYear(LocalDate date) {
		return date.getYear() >= 1 && date.getYear() <= MAX_YEAR;
	}
}
