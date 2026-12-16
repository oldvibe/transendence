package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterEnums;
import ma.wcupatlas.modules.catalog.CatalogFilterNumbers;
import ma.wcupatlas.modules.restaurants.entity.Cuisine;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/**
 * Filters of the restaurant list. A null field means that the filter was not sent.
 *
 * <p>Always build it with {@link #of}, which checks the values. A wrong value is
 * refused with a 400 and never ignored: otherwise the visitor would believe the
 * results are filtered when they are not.
 */
public record RestaurantQuery(
		UUID cityId,
		CuisineParam cuisine,
		PriceRangeParam priceRange,
		BigDecimal minRating,
		BigDecimal maxDistanceToStadiumKm,
		String search) {

	/** Raw {@code priceRange} request value; see {@link CatalogFilterEnums#parse} for why it stays text. */
	public record PriceRangeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static PriceRangeParam of(String value) {
			return new PriceRangeParam(value);
		}

		/**
		 * The price range, or null when the filter was not sent.
		 *
		 * @throws BusinessException 400 INVALID_RESTAURANT_PRICE_RANGE for an unknown value
		 */
		public PriceRange toEnum() {
			return CatalogFilterEnums.parse(PriceRange.class, value, ErrorCode.INVALID_RESTAURANT_PRICE_RANGE,
					"Choose Budget, Moderate, or Premium.");
		}
	}

	/** Raw {@code cuisine} request value; see {@link CatalogFilterEnums#parse} for why it stays text. */
	public record CuisineParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static CuisineParam of(String value) {
			return new CuisineParam(value);
		}

		/**
		 * The cuisine, or null when the filter was not sent.
		 *
		 * @throws BusinessException 400 INVALID_CUISINE for an unknown cuisine code
		 */
		public Cuisine toEnum() {
			return CatalogFilterEnums.parse(Cuisine.class, value, ErrorCode.INVALID_CUISINE,
					"Choose a cuisine from the available options.");
		}
	}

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
		if (CatalogFilterNumbers.isOutsideRatingScale(minRating)) {
			throw new BusinessException(ErrorCode.INVALID_RATING, "Rating must be between 0 and 5.");
		}
		if (CatalogFilterNumbers.isNegative(maxDistanceToStadiumKm)) {
			throw new BusinessException(ErrorCode.INVALID_DISTANCE, "Distance to the stadium must be zero or higher.");
		}
		return new RestaurantQuery(cityId, cuisine, priceRange, minRating, maxDistanceToStadiumKm,
				validSearch(search));
	}

	/** Removes the spaces around the search text and checks it; blank text becomes null (no filter). */
	private static String validSearch(String search) {
		if (search == null || search.isBlank()) {
			return null;
		}
		String text = search.strip();
		if (text.length() > MAX_SEARCH_LENGTH) {
			throw new BusinessException(ErrorCode.SEARCH_TOO_LONG, "Keep the search at 120 characters or fewer.");
		}
		// PostgreSQL text cannot contain the NUL character: the query would fail with a 500.
		if (text.indexOf('\0') >= 0) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR,
				LocalizedMessage.of("error.validation.invalidValue", "search"));
		}
		return text;
	}

	/** Shorter version used by the tests: no name search. */
	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating,
			BigDecimal maxDistanceToStadiumKm) {
		return of(cityId, cuisine, priceRange, minRating, maxDistanceToStadiumKm, null);
	}

	/** Shorter version used by the tests: no distance and no name search. */
	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating) {
		return of(cityId, cuisine, priceRange, minRating, null);
	}
}
