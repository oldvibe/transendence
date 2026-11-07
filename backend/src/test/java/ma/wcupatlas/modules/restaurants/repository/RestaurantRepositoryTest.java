package ma.wcupatlas.modules.restaurants.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import ma.wcupatlas.modules.CatalogDataJpaTest;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery.PriceRangeParam;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.service.RestaurantSpecifications;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * T7.1 — restaurant filter specifications against real Postgres 17: each
 * filter alone, combined, all-nulls, pagination, sort, empty. cuisine is a
 * case-insensitive contains-query (T6.1).
 */
class RestaurantRepositoryTest extends CatalogDataJpaTest {

	@Autowired
	private RestaurantRepository restaurantRepository;
	@Autowired
	private CityRepository cityRepository;

	private City casablanca;
	private City rabat;

	@BeforeEach
	void seed() {
		casablanca = persist(cityRepository, TestData.city("Casablanca", "casablanca"));
		rabat = persist(cityRepository, TestData.city("Rabat", "rabat"));

		persist(restaurantRepository, TestData.restaurant(casablanca, "Tanjia House", "Moroccan", PriceRange.MID, "4.40", "1.20"));
		persist(restaurantRepository, TestData.restaurant(casablanca, "Pasta Corner", "Italian", PriceRange.BUDGET, "4.10", "2.50"));
		persist(restaurantRepository, TestData.restaurant(casablanca, "Sushi Ryu", "Japanese", PriceRange.PREMIUM, "4.80", "6.00"));
		persist(restaurantRepository, TestData.restaurant(rabat, "Rabat Tagine", "Moroccan", PriceRange.BUDGET, "3.90", "0.80"));
	}

	private List<String> names(RestaurantQuery query) {
		return restaurantRepository.findAll(RestaurantSpecifications.of(query)).stream()
				.map(Restaurant::getName).sorted().toList();
	}

	@Test
	void cityFilterAlone() {
		var result = names(RestaurantQuery.of(casablanca.getId(), null, null, null));
		assertThat(result).containsExactly("Pasta Corner", "Sushi Ryu", "Tanjia House");
	}

	@Test
	void cuisineContainsIsCaseInsensitive() {
		var upper = names(RestaurantQuery.of(null, "MOROCCAN", null, null));
		assertThat(upper).containsExactly("Rabat Tagine", "Tanjia House");

		var partial = names(RestaurantQuery.of(null, "ital", null, null));
		assertThat(partial).containsExactly("Pasta Corner");
	}

	@Test
	void cuisineContainsTreatsSqlLikeWildcardsAndEscapeCharacterAsLiteralText() {
		persist(restaurantRepository, TestData.restaurant(casablanca, "Percent Kitchen", "100% fresh",
				PriceRange.MID, "4.20", "1.00"));
		persist(restaurantRepository, TestData.restaurant(casablanca, "Underscore Kitchen", "farm_to_table",
				PriceRange.MID, "4.20", "1.00"));
		persist(restaurantRepository, TestData.restaurant(casablanca, "Backslash Kitchen", "east\\west",
				PriceRange.MID, "4.20", "1.00"));

		assertThat(names(RestaurantQuery.of(null, "%", null, null))).containsExactly("Percent Kitchen");
		assertThat(names(RestaurantQuery.of(null, "_", null, null))).containsExactly("Underscore Kitchen");
		assertThat(names(RestaurantQuery.of(null, "\\", null, null))).containsExactly("Backslash Kitchen");
	}

	@Test
	void priceRangeAlone() {
		var budget = names(RestaurantQuery.of(null, null, PriceRangeParam.of("BUDGET"), null));
		assertThat(budget).containsExactly("Pasta Corner", "Rabat Tagine");

		var premium = names(RestaurantQuery.of(null, null, PriceRangeParam.of("PREMIUM"), null));
		assertThat(premium).containsExactly("Sushi Ryu");
	}

	@Test
	void minRatingAlone() {
		var result = names(RestaurantQuery.of(null, null, null, new BigDecimal("4.40")));
		assertThat(result).containsExactly("Sushi Ryu", "Tanjia House");
	}

	@Test
	void combinedFilters() {
		var result = names(RestaurantQuery.of(casablanca.getId(), "Moroccan", PriceRangeParam.of("MID"),
				new BigDecimal("4.00")));
		assertThat(result).containsExactly("Tanjia House");
	}

	@Test
	void allNullsReturnsEveryRowInBothCities() {
		assertThat(names(RestaurantQuery.of(null, null, null, null))).hasSize(4);
	}

	@Test
	void noMatchYieldsEmptyResult() {
		var result = restaurantRepository.findAll(
				RestaurantSpecifications.of(RestaurantQuery.of(null, "vietnamese", null, null)));
		assertThat(result).isEmpty();
	}

	@Test
	void minRatingIsInclusive() {
		var atBoundary = names(RestaurantQuery.of(null, null, null, new BigDecimal("3.90")));
		assertThat(atBoundary).contains("Rabat Tagine");
	}

	@Test
	void paginationAndSort() {
		Page<Restaurant> page0 = restaurantRepository.findAll(
				RestaurantSpecifications.of(RestaurantQuery.of(null, null, null, null)), PageRequest.of(0, 3));
		assertThat(page0.getContent()).hasSize(3);
		assertThat(page0.getTotalElements()).isEqualTo(4);
		assertThat(page0.getTotalPages()).isEqualTo(2);

		List<Restaurant> ratingDesc = restaurantRepository.findAll(
				RestaurantSpecifications.of(RestaurantQuery.of(null, null, null, null)),
				Sort.by(Sort.Direction.DESC, "ratingAvg"));
		assertThat(ratingDesc).extracting(Restaurant::getName).first().isEqualTo("Sushi Ryu");
	}
}
