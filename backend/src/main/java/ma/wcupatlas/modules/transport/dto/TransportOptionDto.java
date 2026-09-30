package ma.wcupatlas.modules.transport.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Transport option list item — GET /api/v1/transport (docs/api-conventions.md
 * "Catalog — M3"). List-only endpoint: no separate detail DTO. price (12,2)
 * per frozen rule 2; WALK rows carry price 0.
 */
public record TransportOptionDto(
		UUID id,
		String name,
		String mode,
		String lineName,
		String fromArea,
		String toArea,
		BigDecimal price,
		Integer durationMin,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
