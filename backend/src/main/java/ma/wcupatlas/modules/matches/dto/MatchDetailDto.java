package ma.wcupatlas.modules.matches.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Match detail — GET /api/v1/matches/{matchId}: same shape as MatchDto
 * (stage as UPPER_SNAKE_CASE string, ISO-8601 UTC kickoff) per contract.
 */
public record MatchDetailDto(
		UUID id,
		String matchCode,
		String homeTeam,
		String awayTeam,
		Instant kickoffAt,
		String stage,
		UUID cityId,
		String cityName) {
}
