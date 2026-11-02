package ma.wcupatlas.modules.hotels.mapper;

import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Hotel entity → DTO. Runs inside the service transaction: city is a LAZY
 * ManyToOne (rule 3) and is flattened to id + name. distanceKm = straight-line
 * distance to the city's PRIMARY stadium — must be stated in the M5 handoff.
 */
public final class HotelMapper {

	private HotelMapper() {
	}

	public static HotelDto toDto(Hotel hotel, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new HotelDto(hotel.getId(), name(translation, hotel.getName()), hotel.getType().name(), hotel.getStars(),
				hotel.getPricePerNight(), hotel.getRatingAvg(), hotel.getDistanceKm(),
				hotel.getLatitude(), hotel.getLongitude(), hotel.getCity().getId(), name(cityTranslation, hotel.getCity().getName()));
	}

	public static HotelDetailDto toDetailDto(Hotel hotel, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new HotelDetailDto(hotel.getId(), name(translation, hotel.getName()), description(translation, hotel.getDescription()), hotel.getImageUrl(),
				hotel.getType().name(), hotel.getStars(), hotel.getPricePerNight(), hotel.getRatingAvg(),
				hotel.getDistanceKm(), hotel.getLatitude(), hotel.getLongitude(),
				hotel.getCity().getId(), name(cityTranslation, hotel.getCity().getName()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
