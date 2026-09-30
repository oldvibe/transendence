package ma.wcupatlas.modules.transport.service;

import java.util.UUID;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import org.springframework.data.jpa.domain.Specification;

/**
 * Transport filter specifications — T6.2. Both filters optional: null = no
 * predicate. Same pattern as
 * {@link ma.wcupatlas.modules.restaurants.service.RestaurantSpecifications}.
 */
public final class TransportSpecifications {

	private TransportSpecifications() {
	}

	public static Specification<TransportOption> of(TransportQuery q) {
		return hasCity(q.cityId())
				.and(hasMode(q.mode() == null ? null : q.mode().toEnum()));
	}

	private static Specification<TransportOption> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	private static Specification<TransportOption> hasMode(ma.wcupatlas.modules.transport.entity.TransportMode mode) {
		return (root, query, cb) -> mode == null ? null : cb.equal(root.get("mode"), mode);
	}
}
