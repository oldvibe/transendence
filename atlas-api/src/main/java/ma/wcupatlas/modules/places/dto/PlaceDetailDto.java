package ma.wcupatlas.modules.places.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Place detail — GET /api/v1/places/{placeId}: adds description/imageUrl on
 * top of {@link PlaceDto} (coords already in the list shape).
 */
public record PlaceDetailDto(
		UUID id,
		String name,
		String description,
		String imageUrl,
		String type,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
