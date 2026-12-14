package ma.wcupatlas.modules.places.service;

import java.util.UUID;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.entity.PlaceType;
import org.springframework.data.jpa.domain.Specification;

/**
 * Place filter specifications — T6.3. Both filters optional: null = no
 * predicate. Same pattern as
 * {@link ma.wcupatlas.modules.restaurants.service.RestaurantSpecifications}.
 */
public final class PlaceSpecifications {

	private PlaceSpecifications() {
	}

	/** AND of the optional city and type filters; null adds no predicate. */
	public static Specification<Place> of(PlaceQuery q) {
		return hasCity(q.cityId())
				.and(hasType(q.type() == null ? null : q.type().toEnum()));
	}

	/** Places in the given city. */
	private static Specification<Place> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	/** Places of one type. */
	private static Specification<Place> hasType(PlaceType type) {
		return (root, query, cb) -> type == null ? null : cb.equal(root.get("type"), type);
	}
}
