package ma.wcupatlas.modules.transport.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Collections;
import java.util.UUID;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import ma.wcupatlas.modules.transport.repository.TransportOptionRepository;
import ma.wcupatlas.modules.transport.service.TransportOptionService;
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
 * T7.2 — transport web slice (T6.2 contract: list-only, unpaginated —
 * response is a plain JSON array, no PageResponse wrapper).
 */
@WebMvcTest(controllers = TransportController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({TransportOptionService.class, ApiLanguageResolver.class})
class TransportControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TransportOptionRepository transportRepository;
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
		TransportOption tram = TestData.transport(casablanca, "Tram T1", TransportMode.TRAM, "Hub", "Stadium", "4.00", 15);
		TransportOption walk = TestData.transport(casablanca, "Walk Corniche", TransportMode.WALKING, "Corniche", "Stadium", "0.00", 25);
		when(transportRepository.findAll(anyTransportSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(tram, walk), PageRequest.of(0, 20), 2));

		mockMvc.perform(get("/api/v1/transport"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Tram T1"))
				.andExpect(jsonPath("$.content[0].mode").value("TRAM"))
				.andExpect(jsonPath("$.content[0].price").value(4.0))
				.andExpect(jsonPath("$.content[1].mode").value("WALKING"))
				.andExpect(jsonPath("$.content[1].price").value(0.0))
				.andExpect(jsonPath("$.content[0].cityId").isNotEmpty());
	}

	@Test
	void cityAndModeFiltersAreAccepted() throws Exception {
		when(transportRepository.findAll(anyTransportSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
		UUID cityId = UUID.randomUUID();
		when(cityRepository.existsById(cityId)).thenReturn(true);

		mockMvc.perform(get("/api/v1/transport").param("cityId", cityId.toString()).param("mode", "TRAM"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void unknownModeValueIs400() throws Exception {
		mockMvc.perform(get("/api/v1/transport").param("mode", "SCOOTER"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Choose a supported transport mode."));
	}

	@Test
	void unknownCityIdIs404NotAnEmptyList() throws Exception {
		when(cityRepository.existsById(any(UUID.class))).thenReturn(false);

		mockMvc.perform(get("/api/v1/transport").param("cityId", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void unparseableCityIdIs400InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/transport").param("cityId", "not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void whitelistedSortPassesToRepository() throws Exception {
		when(transportRepository.findAll(anyTransportSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

		mockMvc.perform(get("/api/v1/transport?sort=name,desc")).andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(transportRepository).findAll(anyTransportSpecification(), pageable.capture());
		assertThat(pageable.getValue().getSort().getOrderFor("name").isDescending()).isTrue();
	}

	private static Specification<TransportOption> anyTransportSpecification() {
		return any();
	}
}
