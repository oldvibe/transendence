package ma.wcupatlas.modules.transport.service;

import java.util.UUID;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.entity.TransportMode;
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

	/** AND of the optional city and mode filters; null adds no predicate. */
	public static Specification<TransportOption> of(TransportQuery q) {
		return isListed()
				.and(hasCity(q.cityId()))
				.and(hasMode(q.mode() == null ? null : q.mode().toEnum()));
	}

	/** Only rows that were verified; see {@link ma.wcupatlas.modules.catalog.entity.CatalogItem}. */
	private static Specification<TransportOption> isListed() {
		return (root, query, cb) -> cb.isTrue(root.get("listed"));
	}

	/** Options in the given city. */
	private static Specification<TransportOption> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	/** Options of one transport mode. */
	private static Specification<TransportOption> hasMode(TransportMode mode) {
		return (root, query, cb) -> mode == null ? null : cb.equal(root.get("mode"), mode);
	}
}
