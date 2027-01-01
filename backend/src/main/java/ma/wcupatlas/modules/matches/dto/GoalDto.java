package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

public record GoalDto(UUID scorerId, UUID scoringTeamId, UUID assistId, int minute,
        Integer addedTime, String type) {
}
