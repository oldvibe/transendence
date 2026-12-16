package ma.wcupatlas.modules.catalog;

import java.util.Locale;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

/** Shared parsing of the catalog filters that accept a fixed list of values (hotel type, cuisine, …). */
public final class CatalogFilterEnums {

	private CatalogFilterEnums() {
	}

	/**
	 * Converts a request value to its enum constant. Upper and lower case are both accepted.
	 *
	 * <p>The controllers receive these filters as plain text and not as an enum,
	 * because Spring would reject an unknown value with a general error. Here
	 * the visitor gets a message about the filter that is wrong.
	 *
	 * @param value     the raw request value, or null when it was not sent
	 * @param errorCode error code for an unknown value
	 * @param message   message for an unknown value
	 * @return the constant, or null when the value is missing or blank (no filter)
	 * @throws BusinessException 400 when the value is not one of the constants
	 */
	public static <E extends Enum<E>> E parse(Class<E> enumType, String value, ErrorCode errorCode, String message) {
		if (value == null || value.isBlank()) {
			return null;
		}
		// Locale.ROOT: with a Turkish server locale, "station" would become "STATİON" and match nothing.
		String constantName = value.trim().toUpperCase(Locale.ROOT);
		try {
			return Enum.valueOf(enumType, constantName);
		}
		catch (IllegalArgumentException ex) {
			throw new BusinessException(errorCode, message);
		}
	}
}
