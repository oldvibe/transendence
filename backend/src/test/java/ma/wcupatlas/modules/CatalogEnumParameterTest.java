package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

class CatalogEnumParameterTest {

	@Test
	@ResourceLock("default-locale")
	void caseInsensitiveParametersDoNotDependOnServerLocale() {
		Locale previous = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("tr-TR"));
			assertThat(RestaurantQuery.PriceRangeParam.of("moderate").toEnum()).isEqualTo(PriceRange.MODERATE);
			assertThat(RestaurantQuery.CuisineParam.of("moroccan").toEnum()).isEqualTo(
					ma.wcupatlas.modules.restaurants.entity.Cuisine.MOROCCAN);
			assertThat(TransportQuery.ModeParam.of("train").toEnum()).isEqualTo(TransportMode.TRAIN);
			assertThat(PlaceQuery.TypeParam.of("station").toEnum()).isEqualTo(PlaceType.STATION);
		}
		finally {
			Locale.setDefault(previous);
		}
	}
}
