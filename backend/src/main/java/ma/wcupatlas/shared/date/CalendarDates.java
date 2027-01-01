package ma.wcupatlas.shared.date;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public final class CalendarDates {

	private static final int MAX_YEAR = 9999;

	private static final ZoneId MOROCCO_TIME = ZoneId.of("Africa/Casablanca");

	private CalendarDates() {
	}

	public static boolean hasFourDigitYear(LocalDate date) {
		return date.getYear() >= 1 && date.getYear() <= MAX_YEAR;
	}

	public static Instant startOfDayInMorocco(LocalDate day) {
		return day.atStartOfDay(MOROCCO_TIME).toInstant();
	}

	public static LocalDate todayInMorocco() {
		return LocalDate.now(MOROCCO_TIME);
	}
}
