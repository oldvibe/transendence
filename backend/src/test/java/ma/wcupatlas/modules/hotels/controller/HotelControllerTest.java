package ma.wcupatlas.modules.hotels.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.dto.HotelQuery;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.hotels.service.HotelService;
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
 * T7.2 — hotel web slice: list (pagination shape + filter pass-through),
 * detail, 404s, and the three contract 400s — bad UUID/number, invalid
 * filter range, unknown sort key.
 */
@WebMvcTest(controllers = HotelController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({HotelService.class, ApiLanguageResolver.class})
class HotelControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private HotelRepository hotelRepository;
	@MockitoBean
	private CityRepository cityRepository;
	@MockitoBean
	private CatalogLocalizationService catalogLocalizationService;

	@BeforeEach
	void defaultTranslationsToEmpty() {
		when(catalogLocalizationService.forResources(any(), any(), any())).thenReturn(Collections.emptyMap());
	}

	@Test
	void listReturnsFrozenPaginationShapeWithScales() throws Exception {
		City casablanca = TestData.withId(TestData.city("Casablanca", "casablanca"), UUID.randomUUID());
		Hotel hotel = TestData.hotel(casablanca, "Grand Atlas", HotelType.HOTEL, 5, "500.00", "4.50", "1.00");
		when(hotelRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(hotel), PageRequest.of(0, 20), 1));

		mockMvc.perform(get("/api/v1/hotels"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Grand Atlas"))
				.andExpect(jsonPath("$.content[0].type").value("HOTEL"))
				// Frozen rule-2 scales over the wire.
				.andExpect(jsonPath("$.content[0].pricePerNight").value(500.0))
				.andExpect(jsonPath("$.content[0].ratingAvg").value(4.5))
				.andExpect(jsonPath("$.content[0].distanceToStadiumKm").value(1.0))
				.andExpect(jsonPath("$.content[0].cityId").value(casablanca.getId().toString()))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void allFiltersTogetherAreAccepted() throws Exception {
		// The query record is built inside the service, so here we assert the
		// happy path: every filter param parses, validates and returns 200.
		// Filter semantics themselves are covered by HotelRepositoryTest (T7.1).
		when(hotelRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
		UUID cityId = UUID.randomUUID();
		when(cityRepository.existsById(cityId)).thenReturn(true);

		mockMvc.perform(get("/api/v1/hotels").param("cityId", cityId.toString())
						.param("minPrice", "300").param("maxPrice", "900")
						.param("minStars", "4").param("minRating", "4.2")
						.param("maxDistanceToStadiumKm", "10")
						.param("maxDistanceToTransportKm", "3")
						.param("type", "HOTEL"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void sizeAboveCapIsClampedTo100() throws Exception {
		when(hotelRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 100), 0));

		mockMvc.perform(get("/api/v1/hotels?size=500")).andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(hotelRepository).findAll(any(org.springframework.data.jpa.domain.Specification.class), pageable.capture());
		assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
	}

	@Test
	void unknownSortKeyIs400() throws Exception {
		mockMvc.perform(get("/api/v1/hotels?sort=unknown"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("We could not find that sort option. Please choose an available one."));
	}

	@Test
	void invalidMinStarsIs400() throws Exception {
		mockMvc.perform(get("/api/v1/hotels?minStars=6"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Star rating must be between 1 and 5."));
	}

	@Test
	void maxPriceBelowMinPriceIs400() throws Exception {
		mockMvc.perform(get("/api/v1/hotels").param("minPrice", "500").param("maxPrice", "100"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Maximum price must be equal to or higher than minimum price."));
	}

	@Test
	void unparseableMinPriceIs400InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/hotels").param("minPrice", "expensive"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void unknownCityIdIs404NotAnEmptyPage() throws Exception {
		when(cityRepository.existsById(any(UUID.class))).thenReturn(false);

		mockMvc.perform(get("/api/v1/hotels").param("cityId", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void detailReturnsHotelDescriptionAndImageUrl() throws Exception {
		City casablanca = TestData.city("Casablanca", "casablanca");
		Hotel hotel = TestData.withId(
				TestData.hotel(casablanca, "Riad Zitoun", HotelType.RIAD, 3, "800.00", "3.80", "5.00"),
				UUID.randomUUID());
		when(hotelRepository.findById(hotel.getId())).thenReturn(Optional.of(hotel));

		mockMvc.perform(get("/api/v1/hotels/{id}", hotel.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Hotel Riad Zitoun"))
				.andExpect(jsonPath("$.imageUrl").value("img://riad-zitoun"))
				.andExpect(jsonPath("$.stars").value(3));
	}

	@Test
	void detailUnknownIdIs404InStandardShape() throws Exception {
		UUID unknownId = UUID.randomUUID();
		when(hotelRepository.findById(unknownId)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/v1/hotels/{id}", unknownId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.path").value("/api/v1/hotels/" + unknownId));
	}
}
