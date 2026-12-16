package ma.wcupatlas.modules.restaurants.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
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
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.restaurants.service.RestaurantService;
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
 * T7.2 — restaurant web slice: list (pagination shape + filter
 * pass-through), detail, 404, unknown priceRange value 400, unknown sort 400.
 */
@WebMvcTest(controllers = RestaurantController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({RestaurantService.class, ApiLanguageResolver.class})
class RestaurantControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RestaurantRepository restaurantRepository;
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
		City casablanca = TestData.withId(TestData.city("Casablanca", "casablanca"), UUID.randomUUID());
		Restaurant tanjia = TestData.restaurant(casablanca, "Tanjia House", "Moroccan", PriceRange.MODERATE, "4.40", "1.20");
		when(restaurantRepository.findAll(anyRestaurantSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(tanjia), PageRequest.of(0, 20), 1));

		mockMvc.perform(get("/api/v1/restaurants"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Tanjia House"))
				.andExpect(jsonPath("$.content[0].cuisine").value("MOROCCAN"))
				.andExpect(jsonPath("$.content[0].priceRange").value("MODERATE"))
				.andExpect(jsonPath("$.content[0].ratingAvg").value(4.4))
				.andExpect(jsonPath("$.content[0].cityId").isNotEmpty())
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void cuisineAndMinRatingAreAccepted() throws Exception {
		when(restaurantRepository.findAll(anyRestaurantSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

		mockMvc.perform(get("/api/v1/restaurants").param("cuisine", "moroccan").param("minRating", "4"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void unknownPriceRangeValueIs400() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants").param("priceRange", "LUXE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Choose Budget, Moderate, or Premium."));
	}

	@Test
	void invalidMinRatingIs400() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants").param("minRating", "5.5"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Rating must be between 0 and 5."));
	}

	@Test
	void searchOverMaximumLengthIsRejected() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants").param("search", "a".repeat(121)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void unknownSortKeyIs400() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants").param("sort", "price"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("We could not find that sort option. Please choose an available one."));
	}

	@Test
	void whitelistedSortPassesThroughAliased() throws Exception {
		when(restaurantRepository.findAll(anyRestaurantSpecification(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

		mockMvc.perform(get("/api/v1/restaurants?sort=ratingAvg,desc")).andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(restaurantRepository).findAll(anyRestaurantSpecification(), pageable.capture());
		assertThat(pageable.getValue().getSort().getOrderFor("ratingAvg").isDescending()).isTrue();
	}

	@Test
	void unknownCityIdIs404NotAnEmptyPage() throws Exception {
		when(cityRepository.existsById(any(UUID.class))).thenReturn(false);

		mockMvc.perform(get("/api/v1/restaurants").param("cityId", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void detailReturnsRestaurantDescription() throws Exception {
		City casablanca = TestData.city("Casablanca", "casablanca");
		Restaurant sushi = TestData.withId(
				TestData.restaurant(casablanca, "Sushi Ryu", "Japanese", PriceRange.PREMIUM, "4.80", "6.00"),
				UUID.randomUUID());
		when(restaurantRepository.findById(sushi.getId())).thenReturn(Optional.of(sushi));

		mockMvc.perform(get("/api/v1/restaurants/{id}", sushi.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cuisine").value("INTERNATIONAL"))
				.andExpect(jsonPath("$.description").value("Restaurant Sushi Ryu"));
	}

	@Test
	void detailUnknownIdIs404InStandardShape() throws Exception {
		UUID unknownId = UUID.randomUUID();
		when(restaurantRepository.findById(unknownId)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/v1/restaurants/{id}", unknownId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.path").value("/api/v1/restaurants/" + unknownId));
	}

	private static Specification<Restaurant> anyRestaurantSpecification() {
		return any();
	}
}
