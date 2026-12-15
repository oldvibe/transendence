package ma.wcupatlas.modules.matches.dto;

import java.time.Instant;
import java.util.UUID;

/** Match summary used in lists and as the head of {@link MatchDetailsDto}; a team still to be decided is null and {@code demo} marks an invented sample fixture. */
public record MatchDto(UUID id, String matchCode, Instant kickoffAt, String stage,
		String group, String status, MatchScoreDto score, TeamSummaryDto homeTeam,
		TeamSummaryDto awayTeam, MatchLocationDto location, boolean demo) {
}
