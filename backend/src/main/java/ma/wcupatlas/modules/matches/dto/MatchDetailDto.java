package ma.wcupatlas.modules.matches.dto;

import java.time.Instant;
import java.util.UUID;

public record MatchDetailDto(UUID id, String matchCode, Instant kickoffAt, String stage,
		String group, String status, MatchScoreDto score, TeamSummaryDto homeTeam,
		TeamSummaryDto awayTeam, MatchLocationDto location) {
}
