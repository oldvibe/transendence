package ma.wcupatlas.modules.places.dto;

import java.math.BigDecimal;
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
		java.time.Instant startsAt,
		java.time.Instant endsAt,
		String imageUrl,
		String description) {
}
