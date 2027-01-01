package ma.wcupatlas.modules.transport.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransportOptionDto(
		UUID id,
		UUID cityId,
		String mode,
		String name,
		String description,
		BigDecimal price,
		BigDecimal lat,
		BigDecimal lon) {
}
