package ma.wcupatlas.modules.matches.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.dto.GoalDto;
import ma.wcupatlas.modules.matches.dto.MatchDetailsDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.dto.MatchLineupDto;
import ma.wcupatlas.modules.matches.dto.PlayerDto;
import ma.wcupatlas.modules.matches.dto.TeamHistoryDto;
import ma.wcupatlas.modules.matches.dto.TeamMatchDetailDto;
import ma.wcupatlas.modules.matches.dto.TeamSummaryDto;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchGoal;
import ma.wcupatlas.modules.matches.entity.MatchLineup;
import ma.wcupatlas.modules.matches.entity.Player;
import ma.wcupatlas.modules.matches.entity.Team;
import ma.wcupatlas.modules.matches.mapper.MatchMapper;
import ma.wcupatlas.modules.matches.mapper.TeamMapper;
import ma.wcupatlas.modules.matches.repository.MatchGoalRepository;
import ma.wcupatlas.modules.matches.repository.MatchLineupRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.matches.repository.PlayerRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only match catalog: match lists (all cities or one city) and the match
 * page with goals, lineups, squads and each team's history. City and team names
 * are returned in the requested language.
 *
 * <p>Related rows are always loaded for all matches or teams together, then
 * looked up in a map by id. Loading them one by one inside a loop would send one
 * query per match (the "N+1 queries" problem).
 */
@Service
@Transactional(readOnly = true)
public class MatchService {

	/** Lineup classification is not modelled yet; the detail DTO always reports it as unavailable. */
	private static final String LINEUP_STATUS_UNAVAILABLE = "UNAVAILABLE";

	private final MatchRepository matchRepository;
	private final CityRepository cityRepository;
	private final CatalogLocalizationService catalogLocalizationService;
	private final MatchGoalRepository matchGoalRepository;
	private final MatchLineupRepository matchLineupRepository;
	private final PlayerRepository playerRepository;

	public MatchService(MatchRepository matchRepository, CityRepository cityRepository,
			CatalogLocalizationService catalogLocalizationService, MatchGoalRepository matchGoalRepository,
			MatchLineupRepository matchLineupRepository, PlayerRepository playerRepository) {
		this.matchRepository = matchRepository;
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
		this.matchGoalRepository = matchGoalRepository;
		this.matchLineupRepository = matchLineupRepository;
		this.playerRepository = playerRepository;
	}

	/**
	 * GET /api/v1/matches?cityId=&dateFrom=&dateTo=&page=&size=
	 * All filters optional; an unknown cityId → 404 (not an empty page),
	 * matching the contract's "unknown id → 404".
	 *
	 * @param dateFrom        inclusive lower kickoff bound, or null
	 * @param dateToExclusive exclusive upper kickoff bound, or null
	 */
	public PageResponse<MatchDto> list(UUID cityId, Instant dateFrom, Instant dateToExclusive,
			Pageable pageable, String language) {
		if (cityId != null) {
			requireCity(cityId);
		}
		Page<Match> matches = matchRepository.findAll(
				MatchSpecifications.of(cityId, dateFrom, dateToExclusive),
				WebPageables.withStableOrder(pageable));
		return PageResponse.from(localize(matches, language));
	}

	/** GET /api/v1/cities/{cityId}/matches — 404 when the city doesn't exist. */
	public PageResponse<MatchDto> listByCity(UUID cityId, Pageable pageable, String language) {
		requireCity(cityId);
		Page<Match> matches = matchRepository.findByCityId(cityId, WebPageables.withStableOrder(pageable));
		return PageResponse.from(localize(matches, language));
	}

	/** GET /api/v1/matches/{matchId} — unknown id → 404 via the shared handler. */
	public MatchDetailsDto get(UUID matchId, String language) {
		Match match = matchRepository.findById(matchId)
				.orElseThrow(() -> new ResourceNotFoundException("Match", matchId));
		return details(match, language);
	}

	/** Throws a 404 for an unknown city so filters never silently return an empty page. */
	private void requireCity(UUID cityId) {
		if (!cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
	}

	/** Assembles the match detail page: summary, goals, lineups and one detail block per known team. */
	private MatchDetailsDto details(Match match, String language) {
		CatalogTranslation cityTranslation = catalogLocalizationService.forResource(
				TranslatableResource.CITY, match.getCity().getId(), language);
		Set<UUID> teamIds = teamIds(List.of(match));
		Map<UUID, CatalogTranslation> teamTranslations = catalogLocalizationService.forResources(
				TranslatableResource.TEAM, teamIds, language);
		MatchDto summary = MatchMapper.toDto(match, cityTranslation, teamTranslations);

		Map<UUID, List<Player>> squads = squadsByTeam(teamIds);
		Map<UUID, MatchRepository.TeamHistoryProjection> histories = historiesByTeam(teamIds, match.getKickoffAt());

		return new MatchDetailsDto(summary, goals(match), lineups(match),
				teamDetail(match.getHomeTeamReference(), teamTranslations, squads, histories),
				teamDetail(match.getAwayTeamReference(), teamTranslations, squads, histories));
	}

	/** Goals of the match in time order (minute, then added time). */
	private List<GoalDto> goals(Match match) {
		return matchGoalRepository.findByMatchIdInTimeOrder(match.getId()).stream()
				.map(MatchService::toGoalDto)
				.toList();
	}

	/** Maps a goal to ids only; the client resolves names from the squads. */
	private static GoalDto toGoalDto(MatchGoal goal) {
		// Not every goal has an assist.
		UUID assistId = goal.getAssist() == null ? null : goal.getAssist().getId();
		return new GoalDto(goal.getScorer().getId(), goal.getScoringTeam().getId(), assistId,
				goal.getMinute(), goal.getAddedTime(), goal.getType().name());
	}

	/** Stored lineups ordered by team name; player ids are sorted for a stable response. */
	private List<MatchLineupDto> lineups(Match match) {
		return matchLineupRepository.findByMatchIdOrderByTeamNameAsc(match.getId()).stream()
				.map(MatchService::toLineupDto)
				.toList();
	}

	/** Maps a lineup to its team, sorted player ids and captain id. */
	private static MatchLineupDto toLineupDto(MatchLineup lineup) {
		List<UUID> playerIds = lineup.getPlayers().stream().map(Player::getId).sorted().toList();
		return new MatchLineupDto(lineup.getTeam().getId(), playerIds, lineup.getCaptain().getId());
	}

	/** Players of the given teams grouped by team, each list in jersey-number order. */
	private Map<UUID, List<Player>> squadsByTeam(Set<UUID> teamIds) {
		if (teamIds.isEmpty()) {
			return Map.of();
		}
		return playerRepository.findByTeamIdInOrderByJerseyNumberAsc(teamIds).stream()
				.collect(Collectors.groupingBy(player -> player.getTeam().getId()));
	}

	/**
	 * Aggregated past results per team: completed matches kicked off before
	 * this fixture and before now. Teams with no such match are absent.
	 */
	private Map<UUID, MatchRepository.TeamHistoryProjection> historiesByTeam(Set<UUID> teamIds, Instant kickoffAt) {
		if (teamIds.isEmpty()) {
			return Map.of();
		}
		Map<UUID, MatchRepository.TeamHistoryProjection> histories = new HashMap<>();
		for (MatchRepository.TeamHistoryProjection history
				: matchRepository.aggregateTeamHistory(teamIds, kickoffAt, Instant.now())) {
			histories.put(history.getTeamId(), history);
		}
		return histories;
	}

	/**
	 * Detail block for one side of the match, or null when the side has no
	 * team reference (legacy free-text team). A coach named blank or "TBA" is
	 * returned as null. Flags and lineup status are not stored yet, so {@code flagUrl}
	 * is null and the status is always {@code UNAVAILABLE}.
	 */
	private TeamMatchDetailDto teamDetail(Team team, Map<UUID, CatalogTranslation> translations,
			Map<UUID, List<Player>> squads, Map<UUID, MatchRepository.TeamHistoryProjection> histories) {
		if (team == null) {
			return null;
		}
		TeamSummaryDto summary = TeamMapper.toSummary(team, translations.get(team.getId()));
		List<PlayerDto> squad = squads.getOrDefault(team.getId(), List.of()).stream()
				.map(TeamMapper::toPlayerDto)
				.toList();
		return new TeamMatchDetailDto(team.getId(), summary.name(), team.getCountryCode(), null, coachName(team),
				squad, teamHistory(histories.get(team.getId())), LINEUP_STATUS_UNAVAILABLE);
	}

	/** Team manager, or null when it is missing, blank or the "TBA" placeholder. */
	private static String coachName(Team team) {
		String coach = team.getManager();
		if (coach == null || coach.isBlank() || coach.equalsIgnoreCase("TBA")) {
			return null;
		}
		return coach;
	}

	/**
	 * Converts the SQL aggregate to the DTO; no history → all zeros and a null
	 * win rate. The win rate is a percentage (0–100) of matches played.
	 */
	private static TeamHistoryDto teamHistory(MatchRepository.TeamHistoryProjection history) {
		if (history == null) {
			return new TeamHistoryDto(0, 0, 0, 0, 0, 0, 0, null);
		}
		// Never a division by zero: the query only returns teams with at least one match.
		double winRate = 100.0 * history.getWins() / history.getMatchesPlayed();
		return new TeamHistoryDto(history.getMatchesPlayed(), history.getWins(), history.getDraws(),
				history.getLosses(), history.getGoalsScored(), history.getGoalsConceded(),
				history.getCleanSheets(), winRate);
	}

	/** Maps a page of matches to DTOs, loading city and team translations with one query each. */
	private Page<MatchDto> localize(Page<Match> matches, String language) {
		List<UUID> cityIds = matches.getContent().stream().map(match -> match.getCity().getId()).toList();
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, cityIds, language);
		Map<UUID, CatalogTranslation> teamTranslations = catalogLocalizationService.forResources(
				TranslatableResource.TEAM, teamIds(matches.getContent()), language);
		return matches.map(match -> MatchMapper.toDto(match, cityTranslations.get(match.getCity().getId()),
				teamTranslations));
	}

	/** Ids of the home and away teams, each id once. Older matches may have no team reference. */
	private static Set<UUID> teamIds(List<Match> matches) {
		Set<UUID> teamIds = new LinkedHashSet<>();
		for (Match match : matches) {
			if (match.getHomeTeamReference() != null) {
				teamIds.add(match.getHomeTeamReference().getId());
			}
			if (match.getAwayTeamReference() != null) {
				teamIds.add(match.getAwayTeamReference().getId());
			}
		}
		return teamIds;
	}
}
