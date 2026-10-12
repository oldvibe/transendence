package ma.wcupatlas.modules.places.mapper;

import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.entity.Place;

/**
 * Place entity → DTO (T6.3). Runs inside the service transaction: city is a
 * LAZY ManyToOne (rule 3), flattened to id + name. type goes over the wire
 * as its STRING name (ATTRACTION/FAN_ZONE/EVENT/STATION).
 */
public final class PlaceMapper {

	private PlaceMapper() {
	}

	public static PlaceDto toDto(Place place) {
		return new PlaceDto(place.getId(), place.getName(), place.getType().name(),
				place.getLatitude(), place.getLongitude(), place.getCity().getId(), place.getCity().getName());
	}

	public static PlaceDetailDto toDetailDto(Place place) {
		return new PlaceDetailDto(place.getId(), place.getName(), place.getDescription(), place.getImageUrl(),
				place.getType().name(), place.getLatitude(), place.getLongitude(),
				place.getCity().getId(), place.getCity().getName());
	}
}
