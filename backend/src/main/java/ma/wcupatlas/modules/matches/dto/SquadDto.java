package ma.wcupatlas.modules.matches.dto;

import java.util.List;
import java.util.UUID;

public record SquadDto(UUID teamId, String manager, List<PlayerDto> players) {
}
