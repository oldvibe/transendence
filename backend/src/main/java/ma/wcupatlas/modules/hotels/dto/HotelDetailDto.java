package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Hotel detail; the long translated description is intentionally detail-only. */
public record HotelDetailDto(
		UUID id,
		UUID cityId,
		String name,
		String type,
		Integer stars,
		BigDecimal pricePerNight,
		BigDecimal ratingAvg,
		Integer ratingCount,
		String address,
		BigDecimal lat,
		BigDecimal lon,
		BigDecimal distanceToStadiumKm,
		BigDecimal distanceToTransportKm,
		String imageUrl,
		String description) {
}
