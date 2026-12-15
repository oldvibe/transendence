package ma.wcupatlas.modules.cities.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * City detail — GET /api/v1/cities/{cityId}: adds the long description
 * and the stadium's own position and status on top of {@link CityDto}.
 */
public record CityDetailDto(
		UUID id,
		String name,
		String slug,
		String stadiumName,
		Integer stadiumCapacity,
		long matchCount,
		BigDecimal lat,
		BigDecimal lon,
		String imageUrl,
		String description,
		BigDecimal stadiumLat,
		BigDecimal stadiumLon,
		String stadiumStatus) {
}
