package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.entity.GoalType;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchGoal;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.matches.entity.Player;
import ma.wcupatlas.modules.matches.entity.PlayerPosition;
import ma.wcupatlas.modules.matches.entity.Team;
import ma.wcupatlas.modules.matches.repository.MatchGoalRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.matches.repository.PlayerRepository;
import ma.wcupatlas.modules.matches.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public catalog requests that used to fail with a 500 or return rows in the
 * wrong order, checked over HTTP against real Postgres 17.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
@Transactional
class CatalogEdgeCaseTest {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private CityRepository cities;
	@Autowired
	private HotelRepository hotels;
	@Autowired
	private MatchRepository matches;
	@Autowired
	private TeamRepository teams;
	@Autowired
	private PlayerRepository players;
	@Autowired
	private MatchGoalRepository goals;

	@ParameterizedTest
	@CsvSource({
			"/api/v1/matches,     dateTo,                  +999999999-12-31, INVALID_DATE",
			"/api/v1/matches,     dateFrom,                +300000-01-01,    INVALID_DATE",
			"/api/v1/matches,     dateFrom,                -9999-01-01,      INVALID_DATE",
			"/api/v1/hotels,      page,                    2147483647,       INVALID_PAGE",
			"/api/v1/hotels,      minPrice,                1E-999999,        VALIDATION_ERROR",
			"/api/v1/hotels,      maxPrice,                1E+2147483647,    VALIDATION_ERROR",
			"/api/v1/hotels,      maxDistanceToTransportKm, 1E-999999,       VALIDATION_ERROR",
			"/api/v1/restaurants, minRating,               1E-999999,        VALIDATION_ERROR",
			"/api/v1/restaurants, maxDistanceToStadiumKm,  1E-999999,        VALIDATION_ERROR" })
	void unusableFilterValuesAre400(String path, String parameter, String value, String code) throws Exception {
		mockMvc.perform(get(path).param(parameter, value))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value(code));
	}

	@Test
	void restaurantSearchWithNulCharacterIs400() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants").param("search", "a\0b"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void blankPathIdIs400() throws Exception {
		mockMvc.perform(get("/api/v1/cities/{id}", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.cityId").exists());
	}

	@Test
	void lastSupportedDayAndHighValidPageStillWork() throws Exception {
		mockMvc.perform(get("/api/v1/matches").param("dateTo", "9999-12-31")).andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/hotels").param("page", "1000").param("maxPrice", "1500.50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty());
	}

	@Test
	void unratedHotelsComeLastWhenSortingByStarsDescending() throws Exception {
		City city = cities.saveAndFlush(TestData.city("Edge", "edge-stars"));
		hotels.saveAndFlush(TestData.hotel(city, "Unrated", HotelType.APARTMENT, null, "100", "4", "1"));
		hotels.saveAndFlush(TestData.hotel(city, "Five", HotelType.HOTEL, 5, "100", "4", "1"));
		hotels.saveAndFlush(TestData.hotel(city, "Three", HotelType.HOTEL, 3, "100", "4", "1"));

		mockMvc.perform(get("/api/v1/hotels").param("cityId", city.getId().toString()).param("sort", "stars,desc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Five"))
				.andExpect(jsonPath("$.content[1].name").value("Three"))
				.andExpect(jsonPath("$.content[2].name").value("Unrated"));
	}

	@Test
	void pagesOfEqualSortValuesNeverRepeatOrSkipAHotel() throws Exception {
		City city = cities.saveAndFlush(TestData.city("Edge", "edge-pages"));
		List<String> expected = IntStream.range(0, 7).mapToObj(index -> hotels.saveAndFlush(
				TestData.hotel(city, "Hotel " + index, HotelType.HOTEL, 4, "100", "4", "1")).getId().toString())
				.sorted().toList();

		List<String> seen = new ArrayList<>();
		for (int page = 0; page < 4; page++) {
			String body = mockMvc.perform(get("/api/v1/hotels").param("cityId", city.getId().toString())
							.param("sort", "ratingAvg,desc").param("size", "2").param("page", String.valueOf(page)))
					.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			seen.addAll(com.jayway.jsonpath.JsonPath.read(body, "$.content[*].id"));
		}

		// Equal ratings are ordered by id, whose lower-case text sorts like the UUID bytes.
		assertThat(seen).containsExactlyElementsOf(expected);
	}

	@Test
	void goalWithoutAddedTimeComesBeforeStoppageTimeGoal() {
		City city = cities.saveAndFlush(TestData.city("Edge", "edge-goals"));
		Match match = matches.saveAndFlush(TestData.match(city, "EDGE-GOALS",
				Instant.parse("2030-06-15T18:00:00Z"), MatchStage.GROUP_STAGE));
		Team team = new Team();
		team.setName("Edge team");
		team.setOfficialName("Edge team");
		team.setManager("TBA");
		team.setCountryCode("XEG");
		teams.saveAndFlush(team);
		Player scorer = new Player();
		scorer.setTeam(team);
		scorer.setName("Scorer");
		scorer.setJerseyNumber(9);
		scorer.setPosition(PlayerPosition.FORWARD);
		players.saveAndFlush(scorer);
		goal(match, team, scorer, 45, 2);
		goal(match, team, scorer, 46, null);
		goal(match, team, scorer, 45, null);

		assertThat(goals.findByMatchIdInTimeOrder(match.getId()))
				.extracting(goal -> goal.getMinute() + "+" + goal.getAddedTime())
				.containsExactly("45+null", "45+2", "46+null");
	}

	private void goal(Match match, Team team, Player scorer, int minute, Integer addedTime) {
		MatchGoal goal = new MatchGoal();
		goal.setMatch(match);
		goal.setScoringTeam(team);
		goal.setScorer(scorer);
		goal.setMinute(minute);
		goal.setAddedTime(addedTime);
		goal.setType(GoalType.NORMAL);
		goals.saveAndFlush(goal);
	}
}
