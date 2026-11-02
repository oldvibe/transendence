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

	public static PlaceDto toDto(Place place, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new PlaceDto(place.getId(), name(translation, place.getName()), place.getType().name(),
				place.getLatitude(), place.getLongitude(), place.getCity().getId(), name(cityTranslation, place.getCity().getName()));
	}

	public static PlaceDetailDto toDetailDto(Place place, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new PlaceDetailDto(place.getId(), name(translation, place.getName()), description(translation, place.getDescription()), place.getImageUrl(),
				place.getType().name(), place.getLatitude(), place.getLongitude(),
				place.getCity().getId(), name(cityTranslation, place.getCity().getName()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
