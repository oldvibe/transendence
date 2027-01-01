package ma.wcupatlas.modules.matches.dto;

import java.util.List;

public record MatchDetailsDto(MatchDto match, List<GoalDto> goals, List<MatchLineupDto> lineups,
        TeamMatchDetailDto homeTeamDetails, TeamMatchDetailDto awayTeamDetails) {
}
