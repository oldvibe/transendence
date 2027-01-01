package ma.wcupatlas.modules.cities.dto;

import java.math.BigDecimal;
import java.util.UUID;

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
