package ma.wcupatlas.modules.matches.dto;

/** A team's earlier completed matches in this database; {@code winPercentage} (0–100) is null without any. */
public record TeamHistoryDto(long matchesPlayed, long wins, long draws, long losses,
        long goalsScored, long goalsConceded, long cleanSheets, Double winPercentage) {
}
