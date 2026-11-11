package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.UUID;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.LocalizedMessage;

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
		BigDecimal maxDistanceKm) {

	public static HotelQuery of(UUID cityId, BigDecimal minPrice, BigDecimal maxPrice,
			Integer minStars, BigDecimal minRating, BigDecimal maxDistanceKm) {
		if (minPrice != null && minPrice.signum() < 0) {
			throw new BusinessException(LocalizedMessage.of("error.validation.nonNegative", "minPrice"));
		}
		if (maxPrice != null && maxPrice.signum() < 0) {
			throw new BusinessException(LocalizedMessage.of("error.validation.nonNegative", "maxPrice"));
		}
		if (minStars != null && (minStars < 1 || minStars > 5)) {
			throw new BusinessException(LocalizedMessage.of("error.validation.between", "minStars", 1, 5));
		}
		if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(new BigDecimal("5")) > 0)) {
			throw new BusinessException(LocalizedMessage.of("error.validation.between", "minRating", 0, 5));
		}
		if (maxDistanceKm != null && maxDistanceKm.signum() < 0) {
			throw new BusinessException(LocalizedMessage.of("error.validation.nonNegative", "maxDistanceKm"));
		}
		if (minPrice != null && maxPrice != null && maxPrice.compareTo(minPrice) < 0) {
			throw new BusinessException(LocalizedMessage.of("error.validation.maxPriceAtLeastMinPrice"));
		}
		return new HotelQuery(cityId, minPrice, maxPrice, minStars, minRating, maxDistanceKm);
	}
}
