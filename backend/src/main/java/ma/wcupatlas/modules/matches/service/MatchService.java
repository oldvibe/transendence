package ma.wcupatlas.modules.matches.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.dto.GoalDto;
import ma.wcupatlas.modules.matches.dto.MatchDetailsDto;
import ma.wcupatlas.modules.matches.dto.MatchLineupDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.mapper.MatchMapper;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.matches.repository.MatchGoalRepository;
import ma.wcupatlas.modules.matches.repository.MatchLineupRepository;
import ma.wcupatlas.modules.matches.repository.PlayerRepository;
import ma.wcupatlas.modules.matches.entity.Team;
import ma.wcupatlas.modules.matches.dto.TeamMatchDetailDto;
import ma.wcupatlas.modules.matches.dto.TeamHistoryDto;
import ma.wcupatlas.modules.matches.mapper.TeamMapper;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MatchService {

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
	 * All filters optional; cityId validated to return 404 (not empty page)
	 * for an unknown city, matching the contract's "unknown id → 404".
	 */
	public PageResponse<MatchDto> list(UUID cityId, java.time.Instant dateFrom, java.time.Instant dateToExclusive,
			Pageable pageable, String language) {
		if (cityId != null && !cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
		Page<ma.wcupatlas.modules.matches.entity.Match> matches = matchRepository.findAll(MatchSpecifications.of(cityId, dateFrom, dateToExclusive), pageable);
		Page<MatchDto> page = localize(matches, language);
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId}/matches — 404 when the city doesn't exist. */
	public PageResponse<MatchDto> listByCity(UUID cityId, Pageable pageable, String language) {
		if (!cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
		Page<MatchDto> page = localize(matchRepository.findByCityId(cityId, pageable), language);
		return PageResponse.from(page);
	}

	/** GET /api/v1/matches/{matchId} — unknown id → 404 via shared handler. */
	public MatchDetailsDto get(UUID matchId, String language) {
		return matchRepository.findById(matchId)
				.map(match -> details(match, language))
				.orElseThrow(() -> new ResourceNotFoundException("Match", matchId));
	}

	private MatchDetailsDto details(ma.wcupatlas.modules.matches.entity.Match match, String language) {
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, Collections.singletonList(match.getCity().getId()), language);
		Map<UUID, CatalogTranslation> teamTranslations = teamTranslations(List.of(match), language);
		MatchDto dto = MatchMapper.toDto(match, cityTranslations.get(match.getCity().getId()), teamTranslations);
		List<GoalDto> goals = matchGoalRepository.findByMatchIdOrderByMinuteAscAddedTimeAsc(match.getId()).stream()
				.map(goal -> new GoalDto(goal.getScorer().getId(), goal.getScoringTeam().getId(),
						goal.getAssist() == null ? null : goal.getAssist().getId(), goal.getMinute(),
						goal.getAddedTime(), goal.getType().name()))
				.toList();
		List<MatchLineupDto> lineups = matchLineupRepository.findByMatchIdOrderByTeamNameAsc(match.getId()).stream()
				.map(lineup -> new MatchLineupDto(lineup.getTeam().getId(),
						lineup.getPlayers().stream().map(player -> player.getId()).sorted().toList(),
						lineup.getCaptain().getId()))
				.toList();
		List<Team> teams = java.util.stream.Stream.of(match.getHomeTeamReference(), match.getAwayTeamReference())
				.filter(java.util.Objects::nonNull).toList();
		List<UUID> teamIds = teams.stream().map(Team::getId).distinct().toList();
		Map<UUID, List<ma.wcupatlas.modules.matches.entity.Player>> squads = teamIds.isEmpty() ? Map.of()
				: playerRepository.findByTeamIdInOrderByJerseyNumberAsc(teamIds).stream()
					.collect(java.util.stream.Collectors.groupingBy(player -> player.getTeam().getId()));
		Map<UUID, MatchRepository.TeamHistoryProjection> histories = teamIds.isEmpty() ? Map.of()
				: matchRepository.aggregateTeamHistory(teamIds, match.getKickoffAt(), java.time.Instant.now()).stream()
					.collect(java.util.stream.Collectors.toMap(MatchRepository.TeamHistoryProjection::getTeamId, java.util.function.Function.identity()));
		return new MatchDetailsDto(dto, goals, lineups,
				teamDetail(match.getHomeTeamReference(), teamTranslations, squads, histories),
				teamDetail(match.getAwayTeamReference(), teamTranslations, squads, histories));
	}

	private TeamMatchDetailDto teamDetail(Team team, Map<UUID, CatalogTranslation> translations,
			Map<UUID, List<ma.wcupatlas.modules.matches.entity.Player>> squads,
			Map<UUID, MatchRepository.TeamHistoryProjection> histories) {
		if (team == null) return null;
		var summary = TeamMapper.toSummary(team, translations.get(team.getId()));
		var history = histories.get(team.getId());
		TeamHistoryDto stats = history == null ? new TeamHistoryDto(0, 0, 0, 0, 0, 0, 0, null)
				: new TeamHistoryDto(history.getMatchesPlayed(), history.getWins(), history.getDraws(), history.getLosses(),
						history.getGoalsScored(), history.getGoalsConceded(), history.getCleanSheets(),
						100.0 * history.getWins() / history.getMatchesPlayed());
		String coach = team.getManager();
		if (coach == null || coach.isBlank() || coach.equalsIgnoreCase("TBA")) coach = null;
		return new TeamMatchDetailDto(team.getId(), summary.name(), team.getCountryCode(), null, coach,
				squads.getOrDefault(team.getId(), List.of()).stream().map(TeamMapper::toPlayerDto).toList(), stats, "UNAVAILABLE");
	}

	private Page<MatchDto> localize(Page<ma.wcupatlas.modules.matches.entity.Match> matches, String language) {
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, matches.getContent().stream().map(match -> match.getCity().getId()).toList(), language);
		Map<UUID, CatalogTranslation> teamTranslations = teamTranslations(matches.getContent(), language);
		return matches.map(match -> MatchMapper.toDto(match, cityTranslations.get(match.getCity().getId()), teamTranslations));
	}

	private Map<UUID, CatalogTranslation> teamTranslations(
			List<ma.wcupatlas.modules.matches.entity.Match> matches, String language) {
		List<UUID> ids = matches.stream().flatMap(match -> java.util.stream.Stream.of(
				match.getHomeTeamReference(), match.getAwayTeamReference())).filter(java.util.Objects::nonNull)
				.map(team -> team.getId()).distinct().toList();
		return catalogLocalizationService.forResources(TranslatableResource.TEAM, ids, language);
	}
}
