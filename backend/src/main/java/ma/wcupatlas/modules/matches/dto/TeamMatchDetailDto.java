package ma.wcupatlas.modules.matches.dto;

import java.util.List;
import java.util.UUID;

public record TeamMatchDetailDto(UUID id, String name, String countryCode, String flagUrl,
        String coach, List<PlayerDto> squad, TeamHistoryDto history,
        String lineupStatus) {
}
