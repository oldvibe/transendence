package ma.wcupatlas.modules.matches.mapper;

import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.matches.dto.PlayerDto;
import ma.wcupatlas.modules.matches.dto.PlayerStatsDto;
import ma.wcupatlas.modules.matches.dto.TeamSummaryDto;
import ma.wcupatlas.modules.matches.entity.Player;
import ma.wcupatlas.modules.matches.entity.Team;

public final class TeamMapper {
    private TeamMapper() {
    }

    public static TeamSummaryDto toSummary(Team team, CatalogTranslation translation) {
        return new TeamSummaryDto(team.getId(), CatalogTranslation.nameOr(translation, team.getName()), team.getCountryCode());
    }

    public static PlayerDto toPlayerDto(Player player) {
        return new PlayerDto(player.getId(), player.getName(), player.getJerseyNumber(), player.getPosition().name(),
                player.getTeam().getId(), new PlayerStatsDto(player.getGoals(), player.getAssists(),
                        player.getYellowCards(), player.getRedCards(), player.getStarts(), player.getMinutesPlayed()));
    }
}
