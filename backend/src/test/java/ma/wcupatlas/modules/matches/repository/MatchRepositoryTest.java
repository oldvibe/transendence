package ma.wcupatlas.modules.matches.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import ma.wcupatlas.modules.CatalogDataJpaTest;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.matches.entity.MatchStatus;
import ma.wcupatlas.modules.matches.entity.Team;
import ma.wcupatlas.modules.matches.service.MatchSpecifications;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * T7.1 — match filter specifications against real Postgres 17: cityId, the
 * dateFrom kickoff lower bound and exclusive upper bound (the controller turns
 * an inclusive Morocco calendar date into the next day), combined, all-nulls,
 * {@link MatchRepository#findByCityId}, pagination, sort.
 */
class MatchRepositoryTest extends CatalogDataJpaTest {

	@Autowired
	private MatchRepository matchRepository;
	@Autowired
	private CityRepository cityRepository;

	private static final Instant JUNE_15 = Instant.parse("2030-06-15T18:00:00Z");
	private static final Instant JUNE_16 = Instant.parse("2030-06-16T18:00:00Z");
	private static final Instant JUNE_20 = Instant.parse("2030-06-20T18:00:00Z");
	private static final Instant JUNE_21 = Instant.parse("2030-06-21T18:00:00Z");
	private static final Instant JUNE_30 = Instant.parse("2030-06-30T18:00:00Z");
	private static final Instant JULY_14 = Instant.parse("2030-07-14T19:00:00Z");

	private City casablanca;
	private City rabat;
	@Autowired private TeamRepository teams;

	@BeforeEach
	void seed() {
		casablanca = persist(cityRepository, TestData.city("Casablanca", "casablanca"));
		rabat = persist(cityRepository, TestData.city("Rabat", "rabat"));

		persist(matchRepository, TestData.match(casablanca, "WC30-M01", JUNE_15, MatchStage.GROUP_STAGE));
		persist(matchRepository, TestData.match(casablanca, "WC30-M02", JULY_14, MatchStage.FINAL));
		persist(matchRepository, TestData.match(rabat, "WC30-M03", JUNE_20, MatchStage.QUARTER_FINAL));
	}

	private List<String> codes(java.util.UUID cityId, Instant from, Instant to) {
		return matchRepository.findAll(MatchSpecifications.of(cityId, from, to)).stream()
				.map(Match::getMatchCode).sorted().toList();
	}

	@Test
	void aggregatesBothSidesAndExcludesUnfinishedAndLaterMatches() {
		Team home = new Team(); home.setName("History A"); home.setOfficialName("History A"); home.setManager("TBA"); home.setCountryCode("XAA");
		Team away = new Team(); away.setName("History B"); away.setOfficialName("History B"); away.setManager("TBA"); away.setCountryCode("XBB");
		home = teams.saveAndFlush(home); away = teams.saveAndFlush(away);
		Match won = TestData.match(casablanca, "HIST-1", Instant.parse("2020-01-01T00:00:00Z"), MatchStage.GROUP_STAGE);
		won.setHomeTeamReference(home); won.setAwayTeamReference(away); won.setStatus(MatchStatus.COMPLETED); won.setHomeScore(2); won.setAwayScore(0); matchRepository.saveAndFlush(won);
		Match draw = TestData.match(casablanca, "HIST-2", Instant.parse("2021-01-01T00:00:00Z"), MatchStage.GROUP_STAGE);
		draw.setHomeTeamReference(away); draw.setAwayTeamReference(home); draw.setStatus(MatchStatus.COMPLETED); draw.setHomeScore(1); draw.setAwayScore(1); matchRepository.saveAndFlush(draw);
		Match scheduled = TestData.match(casablanca, "HIST-3", Instant.parse("2022-01-01T00:00:00Z"), MatchStage.GROUP_STAGE);
		scheduled.setHomeTeamReference(home); scheduled.setAwayTeamReference(away); scheduled.setHomeScore(9); scheduled.setAwayScore(0); matchRepository.saveAndFlush(scheduled);
		var rows = matchRepository.aggregateTeamHistory(List.of(home.getId(), away.getId()), Instant.parse("2025-01-01T00:00:00Z"), Instant.parse("2023-01-01T00:00:00Z"));
		var byId = rows.stream().collect(java.util.stream.Collectors.toMap(MatchRepository.TeamHistoryProjection::getTeamId, java.util.function.Function.identity()));
		assertThat(byId.get(home.getId()).getMatchesPlayed()).isEqualTo(2);
		assertThat(byId.get(home.getId()).getWins()).isEqualTo(1);
		assertThat(byId.get(home.getId()).getDraws()).isEqualTo(1);
		assertThat(byId.get(home.getId()).getGoalsScored()).isEqualTo(3);
		assertThat(byId.get(home.getId()).getGoalsConceded()).isEqualTo(1);
		assertThat(byId.get(away.getId()).getLosses()).isEqualTo(1);
		assertThat(byId.get(home.getId()).getCleanSheets()).isEqualTo(1);
		matchRepository.deleteAll(List.of(won, draw, scheduled));
		teams.deleteAll(List.of(home, away));
	}

	@Test
	void cityFilterAlone() {
		assertThat(codes(casablanca.getId(), null, null)).containsExactly("WC30-M01", "WC30-M02");
	}

	@Test
	void dateWindowUsesExclusiveUpperBound() {
		assertThat(codes(null, JUNE_15, JUNE_21)).containsExactly("WC30-M01", "WC30-M03");
	}

	@Test
	void dateFromAlone() {
		assertThat(codes(null, JUNE_20, null)).containsExactly("WC30-M02", "WC30-M03");
	}

	@Test
	void dateToAlone() {
		assertThat(codes(null, null, JUNE_16)).containsExactly("WC30-M01");
	}

	@Test
	void combinedCityAndWindow() {
		assertThat(codes(casablanca.getId(), JUNE_16, JULY_14.plusSeconds(24 * 60 * 60))).containsExactly("WC30-M02");
	}

	@Test
	void allNullsReturnsEveryMatch() {
		assertThat(codes(null, null, null)).hasSize(3);
	}

	@Test
	void emptyWindowYieldsEmptyResult() {
		assertThat(codes(null, JUNE_21, JUNE_30)).isEmpty();
	}

	@Test
	void findByCityIdReturnsOnlyThatCitySortedByKickoff() {
		Page<Match> fixtures = matchRepository.findByCityId(casablanca.getId(),
				PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "kickoffAt")));
		assertThat(fixtures.getContent()).extracting(Match::getMatchCode)
				.containsExactly("WC30-M01", "WC30-M02");
	}

	@Test
	void paginationAndSort() {
		Page<Match> page0 = matchRepository.findAll(
				MatchSpecifications.of(null, null, null), PageRequest.of(0, 2));
		assertThat(page0.getContent()).hasSize(2);
		assertThat(page0.getTotalElements()).isEqualTo(3);
		assertThat(page0.getTotalPages()).isEqualTo(2);

		List<Match> byCode = matchRepository.findAll(
				MatchSpecifications.of(null, null, null), Sort.by(Sort.Direction.ASC, "matchCode"));
		assertThat(byCode).extracting(Match::getMatchCode).containsExactly("WC30-M01", "WC30-M02", "WC30-M03");
	}

	@Test
	void countByCityIdInReturnsGroupedMatchTotals() {
		Map<java.util.UUID, Long> counts = matchRepository.countByCityIdIn(List.of(casablanca.getId(), rabat.getId())).stream()
				.collect(java.util.stream.Collectors.toMap(MatchRepository.CityMatchCount::getCityId,
						MatchRepository.CityMatchCount::getMatchCount));

		assertThat(counts).containsEntry(casablanca.getId(), 2L).containsEntry(rabat.getId(), 1L);
	}
}
