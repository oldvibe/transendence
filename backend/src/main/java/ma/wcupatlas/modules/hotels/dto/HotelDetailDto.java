package ma.wcupatlas.modules.hotels.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Hotel detail — GET /api/v1/hotels/{hotelId}: adds description/imageUrl
 * on top of {@link HotelDto}.
 */
public record HotelDetailDto(
		UUID id,
		String name,
		String description,
		String imageUrl,
		String type,
		Integer stars,
		BigDecimal pricePerNight,
		BigDecimal ratingAvg,
		BigDecimal distanceKm,
		BigDecimal latitude,
		BigDecimal longitude,
		UUID cityId,
		String cityName) {
}
