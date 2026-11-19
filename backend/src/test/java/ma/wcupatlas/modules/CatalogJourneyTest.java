package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * T7.3 — full-stack journey over one real Postgres 17: {@code /cities} →
 * {@code /cities/{id}/matches} → {@code /hotels?cityId=&minRating=4}.
 *
 * <p>Complete context (controllers → services → repositories → container
 * datasource), real HTTP + JSON through MockMvc, real transactions. Flyway
 * stays off (V1 still a placeholder — see src/test/resources/application.yml);
 * boot-time parity with the Flyway schema is the separately-tracked
 * pending-verification item, not this test's job.
 *
 * <p>Security filters are ON (2026-10-03): the public-GET whitelist landed in
 * SecurityConfig, so the journey runs unauthenticated — exactly what M4/M5 get
 * at runtime. Writes still 401 until M2's auth lands; /v3/api-docs and
 * /actuator/health are public too.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class CatalogJourneyTest {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private CityRepository cityRepository;
	@Autowired
	private MatchRepository matchRepository;
	@Autowired
	private HotelRepository hotelRepository;
	@Autowired
	private JdbcTemplate jdbc;
	@Autowired
	private TransactionTemplate transactionTemplate;

	private City casablanca;

	@BeforeEach
	void seed() {
		casablanca = transactionTemplate.execute(tx -> {
			City city = cityRepository.saveAndFlush(TestData.city("Casablanca", "casablanca"));
			matchRepository.saveAndFlush(TestData.match(city, "WC30-M01",
					Instant.parse("2030-06-15T18:00:00Z"), MatchStage.GROUP_STAGE));
			matchRepository.saveAndFlush(TestData.match(city, "WC30-M02",
					Instant.parse("2030-07-14T19:00:00Z"), MatchStage.FINAL));
			hotelRepository.saveAndFlush(TestData.hotel(city, "Grand Atlas", HotelType.HOTEL, 5, "500.00", "4.50", "1.00"));
			hotelRepository.saveAndFlush(TestData.hotel(city, "Backpack Inn", HotelType.HOSTEL, null, "120.00", "3.90", "12.00"));
			return city;
		});
	}

	@AfterEach
	void cleanTables() {
		// FK-safe order: catalog rows + matches reference cities (no cascade).
		jdbc.update("DELETE FROM hotels");
		jdbc.update("DELETE FROM restaurants");
		jdbc.update("DELETE FROM transport");
		jdbc.update("DELETE FROM places");
		jdbc.update("DELETE FROM matches");
		jdbc.update("DELETE FROM cities");
	}

	@Test
	void journey_cities_then_cityMatches_then_filteredHotels() throws Exception {
		// 1. GET /api/v1/cities — the entry point of the journey.
		mockMvc.perform(get("/api/v1/cities"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].name").value("Casablanca"))
				.andExpect(jsonPath("$.content[0].matchCount").value(2))
				.andExpect(jsonPath("$.content[0].slug").value("casablanca"));

		// 2. GET /api/v1/cities/{id}/matches — the city's fixtures, frozen shape.
		mockMvc.perform(get("/api/v1/cities/{id}/matches", casablanca.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[0].matchCode").value("WC30-M01"))
				.andExpect(jsonPath("$.content[0].stage").value("GROUP_STAGE"))
				.andExpect(jsonPath("$.content[0].location.cityName").value("Casablanca"));

		// 3. GET /api/v1/hotels?cityId=&minRating=4 — the roadmap's filter flow:
		// only Grand Atlas (4.50) survives; Backpack Inn is 3.90.
		mockMvc.perform(get("/api/v1/hotels")
						.param("cityId", casablanca.getId().toString())
						.param("minRating", "4"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].name").value("Grand Atlas"))
				.andExpect(jsonPath("$.content[0].ratingAvg").value(4.5))
				.andExpect(jsonPath("$.content[0].pricePerNight").value(500.0))
				.andExpect(jsonPath("$.content[0].cityId").value(casablanca.getId().toString()));
	}

	@Test
	void journey_unknownCityGives404InStandardShape() throws Exception {
		UUID unknown = UUID.randomUUID();
		mockMvc.perform(get("/api/v1/cities/{id}/matches", unknown))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.path").value("/api/v1/cities/" + unknown + "/matches"));
	}

	@Test
	void journey_unknownCityIdOnHotelsGives404NotAnEmptyPage() throws Exception {
		mockMvc.perform(get("/api/v1/hotels").param("cityId", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void journey_publicReadsAndSwaggerAndHealthAreOpen() throws Exception {
		// Catalog GETs are whitelisted (SecurityConfig) — unauthenticated, like M5's browser.
		mockMvc.perform(get("/api/v1/cities")).andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/hotels")).andExpect(status().isOk());

		// OpenAPI doc (T8.1): public, and the annotations describe the catalog.
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists())
				.andExpect(jsonPath("$.paths['/api/v1/cities']").exists());

		// Docker healthcheck + make verify stay open.
		mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

	@Test
	void journey_writesStay401UntilM2AuthLands() throws Exception {
		// The whitelist is GET-only: a write with a CSRF token but no credentials
		// still hits the chain and gets 401 — M2's JWT filter will own this path.
		mockMvc.perform(post("/api/v1/cities").with(csrf()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void journey_dataIsVisibleAcrossConnectionsAndCleanedUp() {
		// Seeded in a committed transaction — a plain count must see the rows.
		Integer hotels = jdbc.queryForObject("SELECT count(*) FROM hotels", Integer.class);
		assertThat(hotels).isEqualTo(2);

		cleanTables();

		Integer remaining = jdbc.queryForObject("SELECT count(*) FROM cities", Integer.class);
		assertThat(remaining).isZero();
	}
}
