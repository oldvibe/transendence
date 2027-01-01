package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

public record PlayerDto(UUID id, String name, int jerseyNumber, String position,
        UUID teamId, PlayerStatsDto stats) {
}
