package ma.wcupatlas.modules.places.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Place list item — GET /api/v1/places (docs/api-conventions.md
 * "Catalog — M3"). Coords NUMERIC(9,6) per frozen rule 2.
 */
public record PlaceDto(
		UUID id,
		String name,
		String type,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
