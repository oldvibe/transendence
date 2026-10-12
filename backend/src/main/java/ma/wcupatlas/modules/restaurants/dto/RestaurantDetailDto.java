package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Restaurant detail — GET /api/v1/restaurants/{restaurantId}: adds
 * description/imageUrl on top of {@link RestaurantDto}.
 */
public record RestaurantDetailDto(
		UUID id,
		String name,
		String description,
		String imageUrl,
		String cuisine,
		String priceRange,
		BigDecimal ratingAvg,
		BigDecimal distanceKm,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
