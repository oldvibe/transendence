package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

/** Goal as ids only; {@code assistId} and {@code addedTime} are null when there is none. */
public record GoalDto(UUID scorerId, UUID scoringTeamId, UUID assistId, int minute,
        Integer addedTime, String type) {
}
