package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

/** Squad player with position code and tournament statistics. */
public record PlayerDto(UUID id, String name, int jerseyNumber, String position,
        UUID teamId, PlayerStatsDto stats) {
}
