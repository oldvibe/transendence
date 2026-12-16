package ma.wcupatlas.shared.date;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Rules for calendar dates received from clients. */
public final class CalendarDates {

	private static final int MAX_YEAR = 9999;

	private static final ZoneId MOROCCO_TIME = ZoneId.of("Africa/Casablanca");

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

	/** Midnight of {@code day} in Morocco, as an exact moment that can be compared with stored times. */
	public static Instant startOfDayInMorocco(LocalDate day) {
		return day.atStartOfDay(MOROCCO_TIME).toInstant();
	}

	/** The current date in Morocco, where every trip takes place. */
	public static LocalDate todayInMorocco() {
		return LocalDate.now(MOROCCO_TIME);
	}
}
