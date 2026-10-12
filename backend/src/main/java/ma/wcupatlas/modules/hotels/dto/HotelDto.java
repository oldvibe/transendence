package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Hotel list item — GET /api/v1/hotels (docs/api-conventions.md "Catalog — M3").
 * Money (12,2), rating (3,2), distance km (7,2) — frozen rule 2 scales.
 */
public record HotelDto(
		UUID id,
		String name,
		String type,
		Integer stars,
		BigDecimal pricePerNight,
		BigDecimal ratingAvg,
		BigDecimal distanceKm,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
