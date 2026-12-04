package ma.wcupatlas.modules.matches.dto;

import java.util.List;

/** Full fixture read; list routes continue returning {@link MatchDto}. */
public record MatchDetailsDto(MatchDto match, List<GoalDto> goals, List<MatchLineupDto> lineups,
        TeamMatchDetailDto homeTeamDetails, TeamMatchDetailDto awayTeamDetails) {
}
