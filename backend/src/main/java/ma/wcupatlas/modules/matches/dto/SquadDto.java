package ma.wcupatlas.modules.matches.dto;

import java.util.List;
import java.util.UUID;

/** A team's manager and players in jersey-number order. */
public record SquadDto(UUID teamId, String manager, List<PlayerDto> players) {
}
