package ma.wcupatlas.modules.matches.dto;

import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Team data for this match. Squad reflects the current database, not a historical tournament roster.")
public record TeamMatchDetailDto(UUID id, String name, String countryCode, String flagUrl,
        String coach, List<PlayerDto> squad, TeamHistoryDto history,
        @Schema(description = "UNAVAILABLE until lineup classification and status are recorded") String lineupStatus) {
}
