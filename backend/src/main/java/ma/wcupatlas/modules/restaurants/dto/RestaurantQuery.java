package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterNumbers;
import ma.wcupatlas.modules.restaurants.entity.Cuisine;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/**
 * Restaurant search filters — T6.1. Immutable record built via {@link #of},
 * which enforces the roadmap validation: minRating 0–5. Violations →
 * BusinessException → 400 VALIDATION_ERROR in the standard error shape
 * (unknown filter values are never silently dropped — docs/api-conventions.md).
 * Cuisine and price range are stable enum codes; blank filters mean no filter.
 */
public record RestaurantQuery(
		UUID cityId,
		CuisineParam cuisine,
		PriceRangeParam priceRange,
		BigDecimal minRating,
		BigDecimal maxDistanceToStadiumKm,
		String search) {

	/**
	 * Wrapper so the controller can bind the raw {@code priceRange} param
	 * without Spring's enum conversion throwing before validation — unknown
	 * values become a 400 VALIDATION_ERROR with a clear message.
	 */
	public record PriceRangeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static PriceRangeParam of(String value) {
			return new PriceRangeParam(value);
		}

		/**
		 * Parses the value case-insensitively; blank → null (no filter).
		 *
		 * @throws BusinessException 400 INVALID_RESTAURANT_PRICE_RANGE for an unknown value
		 */
		public PriceRange toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return PriceRange.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_RESTAURANT_PRICE_RANGE, "Choose Budget, Moderate, or Premium.");
			}
		}
	}

	/** Raw {@code cuisine} request value; same reasoning as {@link PriceRangeParam}. */
	public record CuisineParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static CuisineParam of(String value) {
			return new CuisineParam(value);
		}

		/**
		 * Parses the value case-insensitively; blank → null (no filter).
		 *
		 * @throws BusinessException 400 INVALID_CUISINE for an unknown cuisine code
		 */
		public Cuisine toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return Cuisine.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_CUISINE, "Choose a cuisine from the available options.");
			}
		}
	}

	/** Upper bound of the 0–5 rating scale. */
	private static final BigDecimal MAX_RATING = new BigDecimal("5");

	/** Longest accepted name search, matching the frontend input's maxlength. */
	private static final int MAX_SEARCH_LENGTH = 120;

	/**
	 * Validates and builds the query; every argument may be null (= no filter).
	 * The search text is stripped, and blank search becomes null.
	 *
	 * @throws BusinessException 400 for a rating outside 0–5, a negative distance,
	 *                           an unusable number, a search longer than 120
	 *                           characters or a search containing a NUL character
	 */
	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating,
			BigDecimal maxDistanceToStadiumKm, String search) {
		CatalogFilterNumbers.requireUsable("minRating", minRating);
		CatalogFilterNumbers.requireUsable("maxDistanceToStadiumKm", maxDistanceToStadiumKm);
		if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(MAX_RATING) > 0)) {
			throw new BusinessException(ErrorCode.INVALID_RATING, "Rating must be between 0 and 5.");
		}
		if (maxDistanceToStadiumKm != null && maxDistanceToStadiumKm.signum() < 0) {
			throw new BusinessException(ErrorCode.INVALID_DISTANCE, "Distance to the stadium must be zero or higher.");
		}
		String normalizedSearch = search == null ? null : search.strip();
		if (normalizedSearch != null && normalizedSearch.length() > MAX_SEARCH_LENGTH) {
			throw new BusinessException(ErrorCode.SEARCH_TOO_LONG, "Keep the search at 120 characters or fewer.");
		}
		// PostgreSQL text cannot contain NUL, so passing it on would fail the query with a 500.
		if (normalizedSearch != null && normalizedSearch.indexOf('\0') >= 0) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR,
				LocalizedMessage.of("error.validation.invalidValue", "search"));
		}
		return new RestaurantQuery(cityId, cuisine, priceRange, minRating, maxDistanceToStadiumKm,
				normalizedSearch == null || normalizedSearch.isBlank() ? null : normalizedSearch);
	}

	/** Test convenience: no name search. */
	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating,
			BigDecimal maxDistanceToStadiumKm) {
		return of(cityId, cuisine, priceRange, minRating, maxDistanceToStadiumKm, null);
	}

	/** Test convenience: the original four filters only. */
	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating) {
		return of(cityId, cuisine, priceRange, minRating, null);
	}
}
