package ma.wcupatlas.modules.matches.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Match list item — GET /api/v1/matches and GET /api/v1/cities/{id}/matches.
 * `cityId`/`cityName` flatten the lazy ManyToOne (rule 3: DTOs over the wire).
 */
public record MatchDto(
		UUID id,
		String matchCode,
		String homeTeam,
		String awayTeam,
		Instant kickoffAt,
		String stage,
		UUID cityId,
		String cityName) {
}
