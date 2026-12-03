package ma.wcupatlas.modules.matches.dto;

import java.util.List;
import java.util.UUID;

public record MatchLineupDto(UUID teamId, List<UUID> playerIds, UUID captainId) {
}
