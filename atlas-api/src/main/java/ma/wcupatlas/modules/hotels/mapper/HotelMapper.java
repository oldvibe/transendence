package ma.wcupatlas.modules.hotels.mapper;

import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.entity.Hotel;

/**
 * Hotel entity → DTO. Runs inside the service transaction: city is a LAZY
 * ManyToOne (rule 3) and is flattened to id + name. distanceKm = straight-line
 * distance to the city's PRIMARY stadium — must be stated in the M5 handoff.
 */
public final class HotelMapper {

	private HotelMapper() {
	}

	public static HotelDto toDto(Hotel hotel) {
		return new HotelDto(hotel.getId(), hotel.getName(), hotel.getType().name(), hotel.getStars(),
				hotel.getPricePerNight(), hotel.getRatingAvg(), hotel.getDistanceKm(),
				hotel.getLatitude(), hotel.getLongitude(), hotel.getCity().getId(), hotel.getCity().getName());
	}

	public static HotelDetailDto toDetailDto(Hotel hotel) {
		return new HotelDetailDto(hotel.getId(), hotel.getName(), hotel.getDescription(), hotel.getImageUrl(),
				hotel.getType().name(), hotel.getStars(), hotel.getPricePerNight(), hotel.getRatingAvg(),
				hotel.getDistanceKm(), hotel.getLatitude(), hotel.getLongitude(),
				hotel.getCity().getId(), hotel.getCity().getName());
	}
}
