package ma.wcupatlas.modules.places.mapper;

import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Place entity → DTO (T6.3). Runs inside the service transaction: city is a
 * LAZY ManyToOne (rule 3), flattened to id + name. type goes over the wire
 * as its STRING name (ATTRACTION/FAN_ZONE/EVENT/STATION).
 */
public final class PlaceMapper {

	private PlaceMapper() {
	}

	public static PlaceDto toDto(Place place, CatalogTranslation translation) {
		return new PlaceDto(place.getId(), place.getCity().getId(), place.getType().name(), name(translation, place.getName()),
				place.getAddress(), place.getLatitude(), place.getLongitude(), place.getStartsAt(), place.getEndsAt(), place.getImageUrl());
	}

	public static PlaceDetailDto toDetailDto(Place place, CatalogTranslation translation) {
		return new PlaceDetailDto(place.getId(), place.getCity().getId(), name(translation, place.getName()), place.getType().name(),
				place.getAddress(), place.getLatitude(), place.getLongitude(), place.getStartsAt(), place.getEndsAt(),
				place.getImageUrl(), description(translation, place.getDescription()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
