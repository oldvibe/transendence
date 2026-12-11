package ma.wcupatlas.modules.places.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.places.service.PlaceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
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
 * T7.2 — place web slice (T6.3 contract: list unpaginated — plain JSON
 * array — plus detail; unknown type value = 400, never silently dropped).
 */
@WebMvcTest(controllers = PlaceController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({PlaceService.class, ApiLanguageResolver.class})
class PlaceControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PlaceRepository placeRepository;
	@MockitoBean
	private CityRepository cityRepository;
	@MockitoBean
	private CatalogLocalizationService catalogLocalizationService;

	@BeforeEach
	void defaultTranslationsToEmpty() {
		when(catalogLocalizationService.forResources(any(), any(), any())).thenReturn(Collections.emptyMap());
	}

	@Test
	void listReturnsPaginationShape() throws Exception {
		City casablanca = TestData.withId(TestData.city("Casablanca", "casablanca"), UUID.randomUUID());
		Place fanZone = TestData.place(casablanca, "Stade Fan Zone", PlaceType.FAN_ZONE);
		Place station = TestData.place(casablanca, "Casa Voyageurs", PlaceType.STATION);
		when(placeRepository.findAll(anyPlaceSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(fanZone, station), PageRequest.of(0, 20), 2));

		mockMvc.perform(get("/api/v1/places"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Stade Fan Zone"))
				.andExpect(jsonPath("$.content[0].type").value("FAN_ZONE"))
				.andExpect(jsonPath("$.content[1].type").value("STATION"))
				.andExpect(jsonPath("$.content[0].cityId").isNotEmpty());
	}

	@Test
	void typeFilterIsAccepted() throws Exception {
		when(placeRepository.findAll(anyPlaceSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
		UUID cityId = UUID.randomUUID();
		when(cityRepository.existsById(cityId)).thenReturn(true);

		mockMvc.perform(get("/api/v1/places").param("cityId", cityId.toString()).param("type", "ATTRACTION"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void unknownTypeValueIs400() throws Exception {
		mockMvc.perform(get("/api/v1/places").param("type", "MUSEUM"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Choose a supported place type."));
	}

	@Test
	void unknownCityIdIs404NotAnEmptyList() throws Exception {
		when(cityRepository.existsById(any(UUID.class))).thenReturn(false);

		mockMvc.perform(get("/api/v1/places").param("cityId", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void unparseableCityIdIs400InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/places").param("cityId", "not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void detailReturnsPlaceDescription() throws Exception {
		City casablanca = TestData.city("Casablanca", "casablanca");
		Place fanZone = TestData.withId(TestData.place(casablanca, "Stade Fan Zone", PlaceType.FAN_ZONE), UUID.randomUUID());
		when(placeRepository.findById(fanZone.getId())).thenReturn(Optional.of(fanZone));

		mockMvc.perform(get("/api/v1/places/{id}", fanZone.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Place Stade Fan Zone"))
				.andExpect(jsonPath("$.type").value("FAN_ZONE"));
	}

	@Test
	void detailUnknownIdIs404InStandardShape() throws Exception {
		UUID unknownId = UUID.randomUUID();
		when(placeRepository.findById(unknownId)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/v1/places/{id}", unknownId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.path").value("/api/v1/places/" + unknownId));
	}

	private static Specification<Place> anyPlaceSpecification() {
		return any();
	}
}
