package ma.wcupatlas.modules.matches.dto;

public record PlayerStatsDto(int goals, int assists, int yellowCards, int redCards,
        int starts, int minutesPlayed) {
}
