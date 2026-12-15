package ma.wcupatlas.modules.matches.dto;

/** A player's tournament totals. */
public record PlayerStatsDto(int goals, int assists, int yellowCards, int redCards,
        int starts, int minutesPlayed) {
}
