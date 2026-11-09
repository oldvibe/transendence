package ma.wcupatlas.modules.matches.mapper;

import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.matches.dto.MatchDetailDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.entity.Match;

/**
 * Match entity → DTO. Must run inside the service transaction — city is a
 * LAZY ManyToOne (rule 3) and is flattened to id + name here.
 */
public final class MatchMapper {

	private MatchMapper() {
	}

	public static MatchDto toDto(Match match, CatalogTranslation cityTranslation) {
		City city = match.getCity();
		return new MatchDto(match.getId(), match.getMatchCode(), match.getHomeTeam(), match.getAwayTeam(),
				match.getKickoffAt(), match.getStage().name(), city.getId(), name(cityTranslation, city.getName()));
	}

	public static MatchDetailDto toDetailDto(Match match, CatalogTranslation cityTranslation) {
		City city = match.getCity();
		return new MatchDetailDto(match.getId(), match.getMatchCode(), match.getHomeTeam(), match.getAwayTeam(),
				match.getKickoffAt(), match.getStage().name(), city.getId(), name(cityTranslation, city.getName()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}
}
