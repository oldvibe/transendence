package ma.wcupatlas.modules.matches.mapper;

import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.matches.dto.PlayerDto;
import ma.wcupatlas.modules.matches.dto.PlayerStatsDto;
import ma.wcupatlas.modules.matches.dto.TeamDto;
import ma.wcupatlas.modules.matches.dto.TeamSummaryDto;
import ma.wcupatlas.modules.matches.entity.Player;
import ma.wcupatlas.modules.matches.entity.Team;

public final class TeamMapper {
    private TeamMapper() {
    }

    public static TeamDto toDto(Team team, CatalogTranslation translation) {
        return new TeamDto(team.getId(), name(team, translation), officialName(team, translation),
                team.getNickname(), team.getCountryCode());
    }

    public static TeamSummaryDto toSummary(Team team, CatalogTranslation translation) {
        return new TeamSummaryDto(team.getId(), name(team, translation), team.getCountryCode());
    }

    public static PlayerDto toPlayerDto(Player player) {
        return new PlayerDto(player.getId(), player.getName(), player.getJerseyNumber(), player.getPosition().name(),
                player.getTeam().getId(), new PlayerStatsDto(player.getGoals(), player.getAssists(),
                        player.getYellowCards(), player.getRedCards(), player.getStarts(), player.getMinutesPlayed()));
    }

    private static String name(Team team, CatalogTranslation translation) {
        return translation == null ? team.getName() : translation.nameOr(team.getName());
    }

    private static String officialName(Team team, CatalogTranslation translation) {
        return translation == null ? team.getOfficialName() : translation.officialNameOr(team.getOfficialName());
    }
}
