package ma.wcupatlas.modules.restaurants.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.entity.Cuisine;
import org.junit.jupiter.api.Test;

class RestaurantSpecificationsTest {

	@Test
	@SuppressWarnings("unchecked")
	void cuisineFilterUsesStableEnumCode() {
		Root<Restaurant> root = mock(Root.class);
		CriteriaQuery<?> query = mock(CriteriaQuery.class);
		CriteriaBuilder builder = mock(CriteriaBuilder.class);
		Path<Cuisine> cuisinePath = mock(Path.class);
		when(root.<Cuisine>get("cuisine")).thenReturn(cuisinePath);

		RestaurantSpecifications.of(RestaurantQuery.of(null, RestaurantQuery.CuisineParam.of("moroccan"), null, null))
				.toPredicate(root, query, builder);

		org.mockito.Mockito.verify(builder).equal(cuisinePath, Cuisine.MOROCCAN);
	}
}
