package ma.wcupatlas.modules.restaurants.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Compact public restaurant representation used by the paginated catalog list. */
public record RestaurantDto(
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
		String imageUrl) {
}
