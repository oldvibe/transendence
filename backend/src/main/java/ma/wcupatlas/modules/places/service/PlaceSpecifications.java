package ma.wcupatlas.modules.places.service;

import java.util.UUID;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.entity.Place;
import org.springframework.data.jpa.domain.Specification;

/**
 * Place filter specifications — T6.3. Both filters optional: null = no
 * predicate. Same pattern as
 * {@link ma.wcupatlas.modules.restaurants.service.RestaurantSpecifications}.
 */
public final class PlaceSpecifications {

	private PlaceSpecifications() {
	}

	public static Specification<Place> of(PlaceQuery q) {
		return hasCity(q.cityId())
				.and(hasType(q.type() == null ? null : q.type().toEnum()));
	}

	private static Specification<Place> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	private static Specification<Place> hasType(ma.wcupatlas.modules.places.entity.PlaceType type) {
		return (root, query, cb) -> type == null ? null : cb.equal(root.get("type"), type);
	}
}
