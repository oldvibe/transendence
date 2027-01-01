package ma.wcupatlas.modules.hotels.mapper;

import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Hotel entity → DTO. The service calls it inside its transaction, because the
 * city is loaded lazily. The entity itself is never sent to the client, so a
 * change in the database does not change the API by accident.
 */
public final class HotelMapper {

	private HotelMapper() {
	}

	public static HotelDto toDto(Hotel hotel, CatalogTranslation translation) {
		return new HotelDto(hotel.getId(), hotel.getCity().getId(),
				CatalogTranslation.nameOr(translation, hotel.getName()), hotel.getType().name(),
				hotel.getStars(), hotel.getPricePerNight(), hotel.getRatingAvg(), hotel.getRatingCount(), hotel.getAddress(),
				hotel.getLatitude(), hotel.getLongitude(), hotel.getDistanceKm(), hotel.getDistanceToTransportKm(), hotel.getImageUrl());
	}

	public static HotelDetailDto toDetailDto(Hotel hotel, CatalogTranslation translation) {
		return new HotelDetailDto(hotel.getId(), hotel.getCity().getId(),
				CatalogTranslation.nameOr(translation, hotel.getName()), hotel.getType().name(),
				hotel.getStars(), hotel.getPricePerNight(), hotel.getRatingAvg(), hotel.getRatingCount(), hotel.getAddress(),
				hotel.getLatitude(), hotel.getLongitude(), hotel.getDistanceKm(), hotel.getDistanceToTransportKm(), hotel.getImageUrl(),
				CatalogTranslation.descriptionOr(translation, hotel.getDescription()));
	}
}
