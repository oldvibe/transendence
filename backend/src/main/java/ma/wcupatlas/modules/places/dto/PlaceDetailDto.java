package ma.wcupatlas.modules.places.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Place detail; the long translated description is intentionally detail-only. */
public record PlaceDetailDto(
		UUID id,
		UUID cityId,
		String name,
		String type,
		String address,
		BigDecimal lat,
		BigDecimal lon,
		Instant startsAt,
		Instant endsAt,
		String imageUrl,
		String description) {
}
