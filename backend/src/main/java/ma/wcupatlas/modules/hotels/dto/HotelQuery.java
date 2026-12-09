package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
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

	public static HotelQuery of(UUID cityId, BigDecimal minPrice, BigDecimal maxPrice,
			Integer minStars, BigDecimal minRating, BigDecimal maxDistanceToStadiumKm,
			BigDecimal maxDistanceToTransportKm, HotelTypeParam type) {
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
		if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(new BigDecimal("5")) > 0)) {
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

	/** Compatibility helper for internal tests while the public parameter is renamed. */
	public static HotelQuery of(UUID cityId, BigDecimal minPrice, BigDecimal maxPrice,
			Integer minStars, BigDecimal minRating, BigDecimal maxDistanceKm) {
		return of(cityId, minPrice, maxPrice, minStars, minRating, maxDistanceKm, null, null);
	}

	public record HotelTypeParam(String value) {

		public static HotelTypeParam of(String value) {
			return new HotelTypeParam(value);
		}

		public ma.wcupatlas.modules.hotels.entity.HotelType toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return ma.wcupatlas.modules.hotels.entity.HotelType.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_HOTEL_TYPE, "Choose a supported hotel type.");
			}
		}
	}
}
