package ma.wcupatlas.modules.places.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Compact public place representation used by the paginated catalog list. */
public record PlaceDto(
		UUID id,
		UUID cityId,
		String type,
		String name,
		String address,
		BigDecimal lat,
		BigDecimal lon,
		Instant startsAt,
		Instant endsAt,
		String imageUrl) {
}
