package ma.wcupatlas.modules.places.service;

import java.util.UUID;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.entity.PlaceType;
import org.springframework.data.jpa.domain.Specification;

public final class PlaceSpecifications {

	private PlaceSpecifications() {
	}

	public static Specification<Place> of(PlaceQuery q) {
		return isListed()
				.and(hasCity(q.cityId()))
				.and(hasType(q.type() == null ? null : q.type().toEnum()));
	}

	private static Specification<Place> isListed() {
		return (root, query, cb) -> cb.isTrue(root.get("listed"));
	}

	private static Specification<Place> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	private static Specification<Place> hasType(PlaceType type) {
		return (root, query, cb) -> type == null ? null : cb.equal(root.get("type"), type);
	}
}
