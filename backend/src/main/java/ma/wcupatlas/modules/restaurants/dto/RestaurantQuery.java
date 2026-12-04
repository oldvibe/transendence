package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.shared.exception.BusinessException;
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

		public static PriceRangeParam of(String value) {
			return new PriceRangeParam(value);
		}

		public ma.wcupatlas.modules.restaurants.entity.PriceRange toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return ma.wcupatlas.modules.restaurants.entity.PriceRange.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException("priceRange: must be one of BUDGET, MODERATE, PREMIUM");
			}
		}
	}

	public record CuisineParam(String value) {

		public static CuisineParam of(String value) {
			return new CuisineParam(value);
		}

		public ma.wcupatlas.modules.restaurants.entity.Cuisine toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return ma.wcupatlas.modules.restaurants.entity.Cuisine.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException("cuisine: must be one of MOROCCAN, MEDITERRANEAN, SEAFOOD, INTERNATIONAL, FAST_FOOD, CAFE");
			}
		}
	}

	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating,
			BigDecimal maxDistanceToStadiumKm, String search) {
		if (minRating != null && (minRating.signum() < 0 || minRating.compareTo(new BigDecimal("5")) > 0)) {
			throw new BusinessException(LocalizedMessage.of("error.validation.between", "minRating", 0, 5));
		}
		if (maxDistanceToStadiumKm != null && maxDistanceToStadiumKm.signum() < 0) {
			throw new BusinessException("maxDistanceToStadiumKm: must be >= 0");
		}
		String normalizedSearch = search == null ? null : search.strip();
		if (normalizedSearch != null && normalizedSearch.length() > 120) {
			throw new BusinessException("search: must be at most 120 characters");
		}
		return new RestaurantQuery(cityId, cuisine, priceRange, minRating, maxDistanceToStadiumKm,
				normalizedSearch == null || normalizedSearch.isBlank() ? null : normalizedSearch);
	}

	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating,
			BigDecimal maxDistanceToStadiumKm) {
		return of(cityId, cuisine, priceRange, minRating, maxDistanceToStadiumKm, null);
	}

	public static RestaurantQuery of(UUID cityId, CuisineParam cuisine, PriceRangeParam priceRange, BigDecimal minRating) {
		return of(cityId, cuisine, priceRange, minRating, null);
	}
}
