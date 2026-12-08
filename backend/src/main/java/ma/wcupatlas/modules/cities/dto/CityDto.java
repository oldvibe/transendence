package ma.wcupatlas.modules.cities.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * City list item — GET /api/v1/cities (docs/api-conventions.md).
 * Entities never cross the wire; camelCase JSON per contract.
 */
public record CityDto(
		UUID id,
		String name,
		String slug,
		String stadiumName,
		Integer stadiumCapacity,
		long matchCount,
		BigDecimal lat,
		BigDecimal lon,
		String imageUrl) {
}
