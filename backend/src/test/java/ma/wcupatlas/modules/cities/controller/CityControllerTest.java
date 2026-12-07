package ma.wcupatlas.modules.cities.controller;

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
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.cities.service.CityService;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.matches.repository.MatchGoalRepository;
import ma.wcupatlas.modules.matches.repository.MatchLineupRepository;
import ma.wcupatlas.modules.matches.repository.PlayerRepository;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * T7.2 — city/match web slice: controllers + real services over mocked
 * repositories (real DTO mapping). Covers the contract quartet per endpoint:
 * 200 list with the frozen PageResponse JSON shape, 200 detail, 404 (shared
 * error shape, canonical code field), 400 (bad UUID / unknown sort). Security
 * filters are off in the slice — chain/whitelist behaviour is covered by
 * CatalogJourneyTest.
 */
@WebMvcTest(controllers = CityController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({CityService.class, MatchService.class, ApiLanguageResolver.class})
class CityControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CityRepository cityRepository;
	@MockitoBean
	private MatchRepository matchRepository;
	@MockitoBean
	private MatchGoalRepository matchGoalRepository;
	@MockitoBean
	private MatchLineupRepository matchLineupRepository;
	@MockitoBean
	private PlayerRepository playerRepository;
	@MockitoBean
	private CatalogLocalizationService catalogLocalizationService;

	@BeforeEach
	void defaultTranslationsToEmpty() {
		when(catalogLocalizationService.forResources(any(), any(), any())).thenReturn(Collections.emptyMap());
	}

	@Test
	void listReturnsFrozenPaginationShape() throws Exception {
		City casablanca = TestData.city("Casablanca", "casablanca");
		when(cityRepository.findAll(any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(casablanca), PageRequest.of(0, 20), 1));
		when(matchRepository.countByCityIdIn(any())).thenReturn(List.of(matchCount(casablanca.getId(), 2)));

		mockMvc.perform(get("/api/v1/cities"))
				.andExpect(status().isOk())
				// Frozen PageResponse contract: exactly these five keys.
				.andExpect(jsonPath("$.content[0].name").value("Casablanca"))
				.andExpect(jsonPath("$.content[0].slug").value("casablanca"))
				.andExpect(jsonPath("$.content[0].matchCount").value(2))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1));
	}

	@Test
	void listPassesPageAndSizeThrough() throws Exception {
		City rabat = TestData.city("Rabat", "rabat");
		when(cityRepository.findAll(any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(rabat), PageRequest.of(1, 5), 6));

		mockMvc.perform(get("/api/v1/cities?page=1&size=5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.size").value(5))
				.andExpect(jsonPath("$.totalElements").value(6))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void listSortUsesWhitelistedField() throws Exception {
		when(cityRepository.findAll(any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

		mockMvc.perform(get("/api/v1/cities?sort=slug")).andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(cityRepository).findAll(pageable.capture());
		assertThat(pageable.getValue().getSort().getOrderFor("slug")).isNotNull();
	}

	@Test
	void listRejectsNegativePageInStandardErrorShape() throws Exception {
		mockMvc.perform(get("/api/v1/cities?page=-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value("Page number must be zero or higher."));
	}

	@Test
	void listRejectsInvalidSortDirectionInStandardErrorShape() throws Exception {
		mockMvc.perform(get("/api/v1/cities?sort=slug,sideways"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value("Choose ascending or descending sort order."));
	}

	@Test
	void detailReturnsCityWithDescription() throws Exception {
		City casablanca = TestData.withId(TestData.city("Casablanca", "casablanca"), UUID.randomUUID());
		when(cityRepository.findById(casablanca.getId())).thenReturn(Optional.of(casablanca));
		when(matchRepository.countByCityIdIn(any())).thenReturn(List.of(matchCount(casablanca.getId(), 2)));

		mockMvc.perform(get("/api/v1/cities/{id}", casablanca.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(casablanca.getId().toString()))
				.andExpect(jsonPath("$.stadiumName").value("Stadium Casablanca"))
				.andExpect(jsonPath("$.matchCount").value(2))
				.andExpect(jsonPath("$.description").value("City Casablanca"));
	}

	@Test
	void detailUnknownIdIs404InStandardShape() throws Exception {
		UUID unknownId = UUID.randomUUID();
		when(cityRepository.findById(unknownId)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/v1/cities/{id}", unknownId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.path").value("/api/v1/cities/" + unknownId));
	}

	@Test
	void cityMatchesReturnFlattenedCityAndStage() throws Exception {
		City casablanca = TestData.withId(TestData.city("Casablanca", "casablanca"), UUID.randomUUID());
		Match match = TestData.match(casablanca, "WC30-M01",
				Instant.parse("2030-06-15T18:00:00Z"), MatchStage.GROUP_STAGE);
		when(cityRepository.existsById(casablanca.getId())).thenReturn(true);
		when(matchRepository.findByCityId(any(UUID.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(match), PageRequest.of(0, 20), 1));

		mockMvc.perform(get("/api/v1/cities/{id}/matches", casablanca.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].matchCode").value("WC30-M01"))
				.andExpect(jsonPath("$.content[0].stage").value("GROUP_STAGE"))
				.andExpect(jsonPath("$.content[0].location.cityName").value("Casablanca"))
				.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void matchesForUnknownCityAre404() throws Exception {
		when(cityRepository.existsById(any(UUID.class))).thenReturn(false);

		mockMvc.perform(get("/api/v1/cities/{id}/matches", UUID.randomUUID()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void unparseableCityIdIs400InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/cities/not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	private static MatchRepository.CityMatchCount matchCount(UUID cityId, long value) {
		return new MatchRepository.CityMatchCount() {
			@Override
			public UUID getCityId() {
				return cityId;
			}

			@Override
			public long getMatchCount() {
				return value;
			}
		};
	}
}
