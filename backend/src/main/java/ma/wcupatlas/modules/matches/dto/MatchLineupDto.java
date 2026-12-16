package ma.wcupatlas.modules.matches.dto;

import java.util.List;
import java.util.UUID;

/** One team's stored lineup: player ids in stable order and the captain's id. */
public record MatchLineupDto(UUID teamId, List<UUID> playerIds, UUID captainId) {
}
