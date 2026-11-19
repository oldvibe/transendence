package ma.wcupatlas.modules.matches.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.matches.service.MatchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * T7.2 — match web slice: list (pagination shape, date filters), detail,
 * 404, and the two contract 400s — unparseable ISO instant and unknown sort.
 */
@WebMvcTest(controllers = MatchController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({MatchService.class, ApiLanguageResolver.class})
class MatchControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MatchRepository matchRepository;
	@MockitoBean
	private CityRepository cityRepository;
	@MockitoBean
	private CatalogLocalizationService catalogLocalizationService;

	@BeforeEach
	void defaultTranslationsToEmpty() {
		when(catalogLocalizationService.forResources(any(), any(), any())).thenReturn(Collections.emptyMap());
	}

	@Test
	void listReturnsFrozenPaginationShape() throws Exception {
		Match match = TestData.match(TestData.city("Casablanca", "casablanca"),
				"WC30-M01", Instant.parse("2030-06-15T18:00:00Z"), MatchStage.GROUP_STAGE);
		when(matchRepository.findAll(any(Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(match), PageRequest.of(0, 20), 1));

		mockMvc.perform(get("/api/v1/matches"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].matchCode").value("WC30-M01"))
				.andExpect(jsonPath("$.content[0].stage").value("GROUP_STAGE"))
				.andExpect(jsonPath("$.content[0].location.cityName").value("Casablanca"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void dateWindowAndCityAreAccepted() throws Exception {
		when(matchRepository.findAll(any(Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
		UUID cityId = UUID.randomUUID();
		when(cityRepository.existsById(cityId)).thenReturn(true);

		mockMvc.perform(get("/api/v1/matches").param("cityId", cityId.toString())
						.param("dateFrom", "2030-06-01T00:00:00Z")
						.param("dateTo", "2030-06-30T00:00:00Z"))
				.andExpect(status().isOk());
	}

	@Test
	void unparseableDateIs400InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/matches").param("dateFrom", "15/06/2030"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("dateFrom: invalid ISO-8601 instant (expected e.g. 2026-06-14T18:00:00Z)"));
	}

	@Test
	void unknownSortFieldIs400() throws Exception {
		mockMvc.perform(get("/api/v1/matches").param("sort", "homeTeam"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Unknown sort field: homeTeam"));
	}

	@Test
	void whitelistedSortPassesThrough() throws Exception {
		when(matchRepository.findAll(any(Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

		mockMvc.perform(get("/api/v1/matches?sort=matchCode,desc")).andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(matchRepository).findAll(any(Specification.class), pageable.capture());
		assertThat(pageable.getValue().getSort().getOrderFor("matchCode").isDescending()).isTrue();
	}

	@Test
	void unknownCityIdIs404NotAnEmptyPage() throws Exception {
		when(cityRepository.existsById(any(UUID.class))).thenReturn(false);

		mockMvc.perform(get("/api/v1/matches").param("cityId", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void detailReturnsApprovedMatchShape() throws Exception {
		Match match = TestData.withId(
				TestData.match(TestData.city("Rabat", "rabat"),
						"WC30-M03", Instant.parse("2030-06-16T18:00:00Z"), MatchStage.QUARTER_FINAL),
				UUID.randomUUID());
		when(matchRepository.findById(match.getId())).thenReturn(Optional.of(match));

		mockMvc.perform(get("/api/v1/matches/{id}", match.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.homeTeam.name").value("Morocco"))
				.andExpect(jsonPath("$.kickoffAt").value("2030-06-16T18:00:00Z"))
				.andExpect(jsonPath("$.status").value("SCHEDULED"))
				.andExpect(jsonPath("$.location.cityName").value("Rabat"));
	}

	@Test
	void detailUnknownIdIs404InStandardShape() throws Exception {
		UUID unknownId = UUID.randomUUID();
		when(matchRepository.findById(unknownId)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/v1/matches/{id}", unknownId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.path").value("/api/v1/matches/" + unknownId));
	}
}
