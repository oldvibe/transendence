package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterEnums;
import ma.wcupatlas.modules.catalog.CatalogFilterNumbers;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ErrorCode;

/**
 * Filters of the hotel list. A null field means that the filter was not sent.
 *
 * <p>Always build it with {@link #of}, which checks the values. A wrong value is
 * refused with a 400 and never ignored: otherwise the visitor would believe the
 * results are filtered when they are not.
 */
public record HotelQuery(
		UUID cityId,
		BigDecimal minPrice,
		BigDecimal maxPrice,
		Integer minStars,
		BigDecimal minRating,
		BigDecimal maxDistanceToStadiumKm,
		BigDecimal maxDistanceToTransportKm,
		HotelTypeParam type) {

	/**
	 * Validates and builds the query; every argument may be null (= no filter).
	 *
	 * @throws BusinessException 400 for a negative price or distance, stars outside 1–5,
	 *                           rating outside 0–5, maxPrice below minPrice or an unusable number
	 */
	public static HotelQuery of(UUID cityId, BigDecimal minPrice, BigDecimal maxPrice,
			Integer minStars, BigDecimal minRating, BigDecimal maxDistanceToStadiumKm,
			BigDecimal maxDistanceToTransportKm, HotelTypeParam type) {
		CatalogFilterNumbers.requireUsable("minPrice", minPrice);
		CatalogFilterNumbers.requireUsable("maxPrice", maxPrice);
		CatalogFilterNumbers.requireUsable("minRating", minRating);
		CatalogFilterNumbers.requireUsable("maxDistanceToStadiumKm", maxDistanceToStadiumKm);
		CatalogFilterNumbers.requireUsable("maxDistanceToTransportKm", maxDistanceToTransportKm);
		requirePriceNotNegative("minPrice", minPrice);
		requirePriceNotNegative("maxPrice", maxPrice);
		if (minStars != null && (minStars < 1 || minStars > 5)) {
			throw new BusinessException(ErrorCode.INVALID_RATING, "Star rating must be between 1 and 5.");
		}
		if (CatalogFilterNumbers.isOutsideRatingScale(minRating)) {
			throw new BusinessException(ErrorCode.INVALID_RATING,
				LocalizedMessage.of("error.validation.between", "minRating", 0, 5));
		}
		if (CatalogFilterNumbers.isNegative(maxDistanceToStadiumKm)) {
			throw new BusinessException(ErrorCode.INVALID_DISTANCE, "Distance to the stadium must be zero or higher.");
		}
		if (CatalogFilterNumbers.isNegative(maxDistanceToTransportKm)) {
			throw new BusinessException(ErrorCode.INVALID_DISTANCE, "Distance to transport must be zero or higher.");
		}
		if (minPrice != null && maxPrice != null && maxPrice.compareTo(minPrice) < 0) {
			throw new BusinessException(ErrorCode.INVALID_PRICE_RANGE,
				"Maximum price must be equal to or higher than minimum price.");
		}
		return new HotelQuery(cityId, minPrice, maxPrice, minStars, minRating,
				maxDistanceToStadiumKm, maxDistanceToTransportKm, type);
	}

	/** Refuses a price below zero; {@code parameter} is its name in the request, for the message. */
	private static void requirePriceNotNegative(String parameter, BigDecimal price) {
		if (CatalogFilterNumbers.isNegative(price)) {
			throw new BusinessException(ErrorCode.NEGATIVE_PRICE,
				LocalizedMessage.of("error.validation.nonNegative", parameter));
		}
	}

	/** Shorter version used by the tests: no transport distance and no type. */
	public static HotelQuery of(UUID cityId, BigDecimal minPrice, BigDecimal maxPrice,
			Integer minStars, BigDecimal minRating, BigDecimal maxDistanceKm) {
		return of(cityId, minPrice, maxPrice, minStars, minRating, maxDistanceKm, null, null);
	}

	/** Raw {@code type} request value; see {@link CatalogFilterEnums#parse} for why it stays text. */
	public record HotelTypeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static HotelTypeParam of(String value) {
			return new HotelTypeParam(value);
		}

		/**
		 * The hotel type, or null when the filter was not sent.
		 *
		 * @throws BusinessException 400 INVALID_HOTEL_TYPE for an unknown type
		 */
		public HotelType toEnum() {
			return CatalogFilterEnums.parse(HotelType.class, value, ErrorCode.INVALID_HOTEL_TYPE,
					"Choose a supported hotel type.");
		}
	}
}
