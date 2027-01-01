package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RestaurantDetailDto(
		UUID id,
		UUID cityId,
		String name,
		String cuisine,
		String priceRange,
		BigDecimal ratingAvg,
		Integer ratingCount,
		String address,
		BigDecimal lat,
		BigDecimal lon,
		BigDecimal distanceToStadiumKm,
		String imageUrl,
		String description) {
}
