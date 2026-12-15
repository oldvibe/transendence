package ma.wcupatlas.modules.matches.mapper;

import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.matches.dto.PlayerDto;
import ma.wcupatlas.modules.matches.dto.PlayerStatsDto;
import ma.wcupatlas.modules.matches.dto.TeamDto;
import ma.wcupatlas.modules.matches.dto.TeamSummaryDto;
import ma.wcupatlas.modules.matches.entity.Player;
import ma.wcupatlas.modules.matches.entity.Team;

/** Team and player entity → DTO; team names use the translation row when it has one. */
public final class TeamMapper {
    private TeamMapper() {
    }

    /** Full team view with translated name and official name. */
    public static TeamDto toDto(Team team, CatalogTranslation translation) {
        return new TeamDto(team.getId(), CatalogTranslation.nameOr(translation, team.getName()),
                CatalogTranslation.officialNameOr(translation, team.getOfficialName()),
                team.getNickname(), team.getCountryCode());
    }

    /** Compact team reference (id, translated name, country code) used inside match DTOs. */
    public static TeamSummaryDto toSummary(Team team, CatalogTranslation translation) {
        return new TeamSummaryDto(team.getId(), CatalogTranslation.nameOr(translation, team.getName()), team.getCountryCode());
    }

    /** Player with position code, team id and tournament statistics. */
    public static PlayerDto toPlayerDto(Player player) {
        return new PlayerDto(player.getId(), player.getName(), player.getJerseyNumber(), player.getPosition().name(),
                player.getTeam().getId(), new PlayerStatsDto(player.getGoals(), player.getAssists(),
                        player.getYellowCards(), player.getRedCards(), player.getStarts(), player.getMinutesPlayed()));
    }
}
