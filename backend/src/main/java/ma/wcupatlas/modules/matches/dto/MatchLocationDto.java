package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

public record MatchLocationDto(UUID cityId, String cityName, String stadiumName) {
}
