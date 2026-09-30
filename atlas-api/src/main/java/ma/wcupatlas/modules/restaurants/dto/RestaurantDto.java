package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Restaurant list item — GET /api/v1/restaurants (docs/api-conventions.md
 * "Catalog — M3"). Money-scale fields per frozen rule 2: rating (3,2),
 * distance km (7,2).
 */
public record RestaurantDto(
		UUID id,
		String name,
		String cuisine,
		String priceRange,
		BigDecimal ratingAvg,
		BigDecimal distanceKm,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
