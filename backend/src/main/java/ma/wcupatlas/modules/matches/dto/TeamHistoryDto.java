package ma.wcupatlas.modules.matches.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Completed, scored database fixtures before this match and before the present. Score comparisons include extra time; shootout scores are not stored. These are database totals, not verified all-time team statistics.")
public record TeamHistoryDto(long matchesPlayed, long wins, long draws, long losses,
        long goalsScored, long goalsConceded, long cleanSheets, Double winPercentage) {
}
