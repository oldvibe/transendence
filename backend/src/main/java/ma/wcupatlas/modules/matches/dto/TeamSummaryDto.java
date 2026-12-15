package ma.wcupatlas.modules.matches.dto;

import java.util.UUID;

/** Compact team reference; legacy free-text teams have a name but no id or country code. */
public record TeamSummaryDto(UUID id, String name, String countryCode) {
}
