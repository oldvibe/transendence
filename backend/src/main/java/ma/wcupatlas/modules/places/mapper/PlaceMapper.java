package ma.wcupatlas.modules.places.mapper;

import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Place entity → DTO (T6.3). Runs inside the service transaction: city is a
 * LAZY ManyToOne (rule 3), flattened to its id. type goes over the wire
 * as its STRING name (ATTRACTION/FAN_ZONE/EVENT/STATION).
 */
public final class PlaceMapper {

	private PlaceMapper() {
	}

	/** List item with the translated name; {@code translation} may be null. */
	public static PlaceDto toDto(Place place, CatalogTranslation translation) {
		return new PlaceDto(place.getId(), place.getCity().getId(), place.getType().name(), CatalogTranslation.nameOr(translation, place.getName()),
				place.getAddress(), place.getLatitude(), place.getLongitude(), place.getStartsAt(), place.getEndsAt(), place.getImageUrl());
	}

	/** Detail view: the list fields plus the translated description. */
	public static PlaceDetailDto toDetailDto(Place place, CatalogTranslation translation) {
		return new PlaceDetailDto(place.getId(), place.getCity().getId(), CatalogTranslation.nameOr(translation, place.getName()), place.getType().name(),
				place.getAddress(), place.getLatitude(), place.getLongitude(), place.getStartsAt(), place.getEndsAt(),
				place.getImageUrl(), CatalogTranslation.descriptionOr(translation, place.getDescription()));
	}
}
