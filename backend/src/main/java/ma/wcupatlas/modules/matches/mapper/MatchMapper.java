package ma.wcupatlas.modules.matches.mapper;

import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.dto.MatchLocationDto;
import ma.wcupatlas.modules.matches.dto.MatchScoreDto;
import ma.wcupatlas.modules.matches.dto.TeamSummaryDto;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.Team;

/**
 * Match entity → DTO. The service calls it inside its transaction, because the
 * city and the teams are loaded lazily.
 */
public final class MatchMapper {

	private MatchMapper() {
	}

	/**
	 * Maps a match with its city/stadium and team names in the requested language.
	 *
	 * @param cityTranslation  the city's translation row, or null for English
	 * @param teamTranslations translation rows keyed by team id (may be empty)
	 */
	public static MatchDto toDto(Match match, CatalogTranslation cityTranslation,
			Map<UUID, CatalogTranslation> teamTranslations) {
		City city = match.getCity();
		return new MatchDto(match.getId(), match.getMatchCode(), match.getKickoffAt(), match.getStage().name(),
				match.getGroupCode(), match.getStatus().name(), score(match),
				team(match.getHomeTeamReference(), match.getHomeTeam(), teamTranslations),
				team(match.getAwayTeamReference(), match.getAwayTeam(), teamTranslations),
				location(city, cityTranslation), match.isDemo());
	}

	/** City id plus translated city and stadium names. */
	private static MatchLocationDto location(City city, CatalogTranslation translation) {
		return new MatchLocationDto(city.getId(), CatalogTranslation.nameOr(translation, city.getName()),
				CatalogTranslation.stadiumNameOr(translation, city.getStadiumName()));
	}

	/**
	 * Team summary from the team reference; older rows without a reference
	 * fall back to the legacy free-text name (no id or country code), or null.
	 */
	private static TeamSummaryDto team(Team team, String legacyName,
			Map<UUID, CatalogTranslation> teamTranslations) {
		if (team != null) {
			return TeamMapper.toSummary(team, teamTranslations.get(team.getId()));
		}
		if (legacyName == null) {
			return null;
		}
		return new TeamSummaryDto(null, legacyName, null);
	}

	/** Score, or null when neither side has a score yet. */
	private static MatchScoreDto score(Match match) {
		if (match.getHomeScore() == null && match.getAwayScore() == null) {
			return null;
		}
		return new MatchScoreDto(match.getHomeScore(), match.getAwayScore());
	}
}
