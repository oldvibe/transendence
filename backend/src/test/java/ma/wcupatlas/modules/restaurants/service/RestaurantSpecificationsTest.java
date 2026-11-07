package ma.wcupatlas.modules.restaurants.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import org.junit.jupiter.api.Test;

class RestaurantSpecificationsTest {

	@Test
	void cuisineSearchEscapesLikeMetacharacters() {
		assertLiteralPattern("%", "%\\%%");
		assertLiteralPattern("_", "%\\_%");
		assertLiteralPattern("\\", "%\\\\%");
		assertLiteralPattern("MOROCCAN", "%moroccan%");
	}

	@SuppressWarnings("unchecked")
	private void assertLiteralPattern(String cuisine, String expectedPattern) {
		Root<Restaurant> root = mock(Root.class);
		CriteriaQuery<?> query = mock(CriteriaQuery.class);
		CriteriaBuilder builder = mock(CriteriaBuilder.class);
		Path<String> cuisinePath = mock(Path.class);
		Expression<String> lowercaseCuisine = mock(Expression.class);
		when(root.<String>get("cuisine")).thenReturn(cuisinePath);
		when(builder.lower(cuisinePath)).thenReturn(lowercaseCuisine);

		RestaurantSpecifications.of(RestaurantQuery.of(null, cuisine, null, null))
				.toPredicate(root, query, builder);

		verify(builder).like(lowercaseCuisine, expectedPattern, '\\');
	}
}
