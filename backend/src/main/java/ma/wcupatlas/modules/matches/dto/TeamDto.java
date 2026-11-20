package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

/** Full team information; squads are deliberately retrieved separately. */
public record TeamDto(UUID id, String name, String officialName, String nickname, String countryCode) {
}
