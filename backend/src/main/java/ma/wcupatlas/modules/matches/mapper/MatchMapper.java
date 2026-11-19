package ma.wcupatlas.modules.matches.mapper;

import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.matches.dto.MatchDetailDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.dto.MatchLocationDto;
import ma.wcupatlas.modules.matches.dto.MatchScoreDto;
import ma.wcupatlas.modules.matches.dto.TeamSummaryDto;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.Team;

/**
 * Match entity → DTO. Must run inside the service transaction — city is a
 * LAZY ManyToOne (rule 3) and is flattened to id + name here.
 */
public final class MatchMapper {

	private MatchMapper() {
	}

	public static MatchDto toDto(Match match, CatalogTranslation cityTranslation) {
		City city = match.getCity();
		return new MatchDto(match.getId(), match.getMatchCode(), match.getKickoffAt(), match.getStage().name(),
				match.getGroupCode(), match.getStatus().name(), score(match), team(match.getHomeTeamReference(), match.getHomeTeam()),
				team(match.getAwayTeamReference(), match.getAwayTeam()), location(city, cityTranslation));
	}

	public static MatchDetailDto toDetailDto(Match match, CatalogTranslation cityTranslation) {
		City city = match.getCity();
		return new MatchDetailDto(match.getId(), match.getMatchCode(), match.getKickoffAt(), match.getStage().name(),
				match.getGroupCode(), match.getStatus().name(), score(match), team(match.getHomeTeamReference(), match.getHomeTeam()),
				team(match.getAwayTeamReference(), match.getAwayTeam()), location(city, cityTranslation));
	}

	private static MatchLocationDto location(City city, CatalogTranslation translation) {
		return new MatchLocationDto(city.getId(), name(translation, city.getName()),
				translation == null ? city.getStadiumName() : translation.stadiumNameOr(city.getStadiumName()));
	}

	private static TeamSummaryDto team(Team team, String legacyName) {
		if (team != null) {
			return new TeamSummaryDto(team.getId(), team.getName(), team.getCountryCode());
		}
		return legacyName == null ? null : new TeamSummaryDto(null, legacyName, null);
	}

	private static MatchScoreDto score(Match match) {
		return match.getHomeScore() == null && match.getAwayScore() == null
				? null : new MatchScoreDto(match.getHomeScore(), match.getAwayScore());
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}
}
