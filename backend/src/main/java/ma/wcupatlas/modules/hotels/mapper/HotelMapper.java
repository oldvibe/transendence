package ma.wcupatlas.modules.hotels.mapper;

import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Hotel entity → DTO. Runs inside the service transaction: city is a LAZY
 * ManyToOne (rule 3) and is flattened to its id. distanceKm = straight-line
 * distance to the city's PRIMARY stadium — must be stated in the M5 handoff.
 */
public final class HotelMapper {

	private HotelMapper() {
	}

	/** List item with the translated name; {@code translation} may be null. */
	public static HotelDto toDto(Hotel hotel, CatalogTranslation translation) {
		return new HotelDto(hotel.getId(), hotel.getCity().getId(), name(translation, hotel.getName()), hotel.getType().name(),
				hotel.getStars(), hotel.getPricePerNight(), hotel.getRatingAvg(), hotel.getRatingCount(), hotel.getAddress(),
				hotel.getLatitude(), hotel.getLongitude(), hotel.getDistanceKm(), hotel.getDistanceToTransportKm(), hotel.getImageUrl());
	}

	/** Detail view: the list fields plus the translated description. */
	public static HotelDetailDto toDetailDto(Hotel hotel, CatalogTranslation translation) {
		return new HotelDetailDto(hotel.getId(), hotel.getCity().getId(), name(translation, hotel.getName()), hotel.getType().name(),
				hotel.getStars(), hotel.getPricePerNight(), hotel.getRatingAvg(), hotel.getRatingCount(), hotel.getAddress(),
				hotel.getLatitude(), hotel.getLongitude(), hotel.getDistanceKm(), hotel.getDistanceToTransportKm(), hotel.getImageUrl(),
				description(translation, hotel.getDescription()));
	}

	/** Translated name or the English fallback; {@code translation} may be null. */
	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	/** Translated description or the English fallback; {@code translation} may be null. */
	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
