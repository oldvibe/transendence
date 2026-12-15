package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

/** Host city and its stadium, with names in the requested language. */
public record MatchLocationDto(UUID cityId, String cityName, String stadiumName) {
}
