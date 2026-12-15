package ma.wcupatlas.modules.matches.dto;

public record TeamHistoryDto(long matchesPlayed, long wins, long draws, long losses,
        long goalsScored, long goalsConceded, long cleanSheets, Double winPercentage) {
}
