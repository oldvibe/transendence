package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.UUID;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/**
 * Restaurant search filters — T6.1. Immutable record built via {@link #of},
 * which enforces the roadmap validation: minRating 0–5. Violations →
 * BusinessException → 400 VALIDATION_ERROR in the standard error shape
 * (unknown filter values are never silently dropped — docs/api-conventions.md).
 * cuisine is free text (no whitelist): blank → no filter, matched
 * case-insensitively as a contains-query.
 */
public record RestaurantQuery(
		UUID cityId,
		String cuisine,
		PriceRangeParam priceRange,
		BigDecimal minRating) {

	/**
	 * Wrapper so the controller can bind the raw {@code priceRange} param
	 * without Spring's enum conversion throwing before validation — unknown
	 * values become a 400 VALIDATION_ERROR with a clear message.
	 */
	public record PriceRangeParam(String value) {

		public static PriceRangeParam of(String value) {
			return new PriceRangeParam(value);
		}

		public ma.wcupatlas.modules.restaurants.entity.PriceRange toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return ma.wcupatlas.modules.restaurants.entity.PriceRange.valueOf(value.trim().toUpperCase());
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(LocalizedMessage.of("error.validation.allowedValues",
						"priceRange", "BUDGET, MID, PREMIUM"));
			}
		}
	}

	public static RestaurantQuery of(UUID cityId, String cuisine, PriceRangeParam priceRange, BigDecimal minRating) {
		if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(new BigDecimal("5")) > 0)) {
			throw new BusinessException(LocalizedMessage.of("error.validation.between", "minRating", 0, 5));
		}
		String normalizedCuisine = (cuisine == null || cuisine.isBlank()) ? null : cuisine.trim();
		return new RestaurantQuery(cityId, normalizedCuisine, priceRange, minRating);
	}
}
