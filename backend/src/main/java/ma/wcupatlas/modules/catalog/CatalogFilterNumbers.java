package ma.wcupatlas.modules.catalog;

import java.math.BigDecimal;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/** Shared checks for the decimal filters (price, rating, distance) of the catalog searches. */
public final class CatalogFilterNumbers {

	/** Far above any real price, rating or distance, and far below PostgreSQL's numeric limits. */
	private static final int MAX_DIGITS = 100;

	/** Ratings go from 0 to 5. */
	private static final BigDecimal MAX_RATING = new BigDecimal("5");

	private CatalogFilterNumbers() {
	}

	/**
	 * Rejects numbers with an extreme exponent, e.g. {@code 1E-999999}.
	 * They are valid {@link BigDecimal}s but PostgreSQL cannot read them, and
	 * expanding a huge exponent would waste memory.
	 *
	 * @param parameter request parameter name used in the error message
	 * @param value     the parsed filter, or null when it was not sent
	 * @throws BusinessException 400 VALIDATION_ERROR for an out-of-range number
	 */
	public static void requireUsable(String parameter, BigDecimal value) {
		if (value == null) {
			return;
		}
		// The cast to long matters: Math.abs(Integer.MIN_VALUE) is still negative for an int.
		long exponentSize = Math.abs((long) value.scale());
		if (exponentSize > MAX_DIGITS || value.precision() > MAX_DIGITS) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR,
					LocalizedMessage.of("error.validation.invalidValue", parameter));
		}
	}

	/** True for a number below zero; false for null, because the filter was not sent. */
	public static boolean isNegative(BigDecimal value) {
		return value != null && value.signum() < 0;
	}

	/** True for a rating outside 0–5; false for null, because the filter was not sent. */
	public static boolean isOutsideRatingScale(BigDecimal rating) {
		if (rating == null) {
			return false;
		}
		return rating.signum() < 0 || rating.compareTo(MAX_RATING) > 0;
	}
}
