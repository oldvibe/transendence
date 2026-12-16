package ma.wcupatlas.modules.catalog;

import java.math.BigDecimal;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/** Shared check for the decimal filters (price, rating, distance) of the catalog searches. */
public final class CatalogFilterNumbers {

	/** Far above any real price, rating or distance, and far below PostgreSQL's numeric limits. */
	private static final int MAX_DIGITS = 100;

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
		if (value != null && (Math.abs((long) value.scale()) > MAX_DIGITS || value.precision() > MAX_DIGITS)) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR,
					LocalizedMessage.of("error.validation.invalidValue", parameter));
		}
	}
}
