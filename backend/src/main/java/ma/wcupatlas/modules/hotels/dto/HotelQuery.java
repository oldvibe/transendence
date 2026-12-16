package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterNumbers;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ErrorCode;

/**
 * Hotel search filters — T5.1. Immutable record built via {@link #of}, which
 * enforces the roadmap validation: minStars 1–5, minRating 0–5,
 * maxPrice ≥ minPrice, no negatives. Violations → BusinessException → 400
 * VALIDATION_ERROR in the standard error shape (unknown filter values are
 * never silently dropped — docs/api-conventions.md).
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

	/** Upper bound of the 0–5 rating scale. */
	private static final BigDecimal MAX_RATING = new BigDecimal("5");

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
		if (minPrice != null && minPrice.signum() < 0) {
			throw new BusinessException(ErrorCode.NEGATIVE_PRICE,
				LocalizedMessage.of("error.validation.nonNegative", "minPrice"));
		}
		if (maxPrice != null && maxPrice.signum() < 0) {
			throw new BusinessException(ErrorCode.NEGATIVE_PRICE,
				LocalizedMessage.of("error.validation.nonNegative", "maxPrice"));
		}
		if (minStars != null && (minStars < 1 || minStars > 5)) {
			throw new BusinessException(ErrorCode.INVALID_RATING, "Star rating must be between 1 and 5.");
		}
		if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(MAX_RATING) > 0)) {
			throw new BusinessException(ErrorCode.INVALID_RATING,
				LocalizedMessage.of("error.validation.between", "minRating", 0, 5));
		}
		if (maxDistanceToStadiumKm != null && maxDistanceToStadiumKm.signum() < 0) {
			throw new BusinessException(ErrorCode.INVALID_DISTANCE, "Distance to the stadium must be zero or higher.");
		}
		if (maxDistanceToTransportKm != null && maxDistanceToTransportKm.signum() < 0) {
			throw new BusinessException(ErrorCode.INVALID_DISTANCE, "Distance to transport must be zero or higher.");
		}
		if (minPrice != null && maxPrice != null && maxPrice.compareTo(minPrice) < 0) {
			throw new BusinessException(ErrorCode.INVALID_PRICE_RANGE, "Maximum price must be equal to or higher than minimum price.");
		}
		return new HotelQuery(cityId, minPrice, maxPrice, minStars, minRating,
				maxDistanceToStadiumKm, maxDistanceToTransportKm, type);
	}

	/** Test convenience: the original six filters, without transport distance or type. */
	public static HotelQuery of(UUID cityId, BigDecimal minPrice, BigDecimal maxPrice,
			Integer minStars, BigDecimal minRating, BigDecimal maxDistanceKm) {
		return of(cityId, minPrice, maxPrice, minStars, minRating, maxDistanceKm, null, null);
	}

	/**
	 * Raw {@code type} request value, kept as text so an unknown value becomes
	 * a clear 400 instead of Spring's generic enum conversion error.
	 */
	public record HotelTypeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static HotelTypeParam of(String value) {
			return new HotelTypeParam(value);
		}

		/**
		 * Parses the value case-insensitively; blank → null (no filter).
		 *
		 * @throws BusinessException 400 INVALID_HOTEL_TYPE for an unknown type
		 */
		public HotelType toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return HotelType.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_HOTEL_TYPE, "Choose a supported hotel type.");
			}
		}
	}
}
