package ma.wcupatlas.modules.restaurants.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import org.junit.jupiter.api.Test;

class RestaurantMapperTest {

	@Test
	void unknownPriceRangeAndRatingStayNull() {
		var city = TestData.withId(TestData.city("Rabat", "rabat"), UUID.randomUUID());
		var restaurant = TestData.restaurant(city, "Dinarjat", "MOROCCAN", PriceRange.BUDGET, "4", "1");
		restaurant.setPriceRange(null);
		restaurant.setRatingAvg(null);

		assertThat(RestaurantMapper.toDto(restaurant, null).priceRange()).isNull();
		assertThat(RestaurantMapper.toDetailDto(restaurant, null).priceRange()).isNull();
		assertThat(RestaurantMapper.toDto(restaurant, null).ratingAvg()).isNull();
	}
}
