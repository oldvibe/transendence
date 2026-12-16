package ma.wcupatlas.modules.places.mapper;

import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Place entity → DTO. The service calls it inside its transaction, because the
 * city is loaded lazily. The entity itself is never sent to the client, so a
 * change in the database does not change the API by accident.
 */
public final class PlaceMapper {

	private PlaceMapper() {
	}

	/** List item with the translated name; {@code translation} may be null. */
	public static PlaceDto toDto(Place place, CatalogTranslation translation) {
		return new PlaceDto(place.getId(), place.getCity().getId(), place.getType().name(),
				CatalogTranslation.nameOr(translation, place.getName()),
				place.getAddress(), place.getLatitude(), place.getLongitude(), place.getStartsAt(), place.getEndsAt(), place.getImageUrl());
	}

	/** Detail view: the list fields plus the translated description. */
	public static PlaceDetailDto toDetailDto(Place place, CatalogTranslation translation) {
		return new PlaceDetailDto(place.getId(), place.getCity().getId(),
				CatalogTranslation.nameOr(translation, place.getName()), place.getType().name(),
				place.getAddress(), place.getLatitude(), place.getLongitude(), place.getStartsAt(), place.getEndsAt(),
				place.getImageUrl(),
				CatalogTranslation.descriptionOr(translation, place.getDescription()));
	}
}
