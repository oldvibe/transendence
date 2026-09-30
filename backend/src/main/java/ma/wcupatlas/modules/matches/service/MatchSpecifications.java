package ma.wcupatlas.modules.matches.service;

import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Match;
import org.springframework.data.jpa.domain.Specification;

/**
 * Optional-filter specifications for GET /api/v1/matches
 * (?cityId=&dateFrom=&dateTo=). Every filter is null-safe: null = no predicate.
 * Pattern reused by the Phase 5/6 catalog modules (JpaSpecificationExecutor, rule 4).
 */
public final class MatchSpecifications {

	private MatchSpecifications() {
	}

	public static Specification<Match> of(UUID cityId, Instant dateFrom, Instant dateTo) {
		return hasCity(cityId).and(kickoffOnOrAfter(dateFrom)).and(kickoffOnOrBefore(dateTo));
	}

	private static Specification<Match> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	private static Specification<Match> kickoffOnOrAfter(Instant dateFrom) {
		return (root, query, cb) -> dateFrom == null ? null : cb.greaterThanOrEqualTo(root.get("kickoffAt"), dateFrom);
	}

	private static Specification<Match> kickoffOnOrBefore(Instant dateTo) {
		return (root, query, cb) -> dateTo == null ? null : cb.lessThanOrEqualTo(root.get("kickoffAt"), dateTo);
	}
}
