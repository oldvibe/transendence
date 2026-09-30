package ma.wcupatlas.modules.places.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import ma.wcupatlas.modules.CatalogDataJpaTest;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.dto.PlaceQuery.TypeParam;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.modules.places.service.PlaceSpecifications;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;

/**
 * T7.1 — place filter specifications against real Postgres 17 (T6.3
 * contract: list unpaginated, filters cityId + type, stable city+name order).
 */
class PlaceRepositoryTest extends CatalogDataJpaTest {

	@Autowired
	private PlaceRepository placeRepository;
	@Autowired
	private CityRepository cityRepository;

	private City casablanca;
	private City rabat;

	@BeforeEach
	void seed() {
		casablanca = persist(cityRepository, TestData.city("Casablanca", "casablanca"));
		rabat = persist(cityRepository, TestData.city("Rabat", "rabat"));

		persist(placeRepository, TestData.place(casablanca, "Old Medina", PlaceType.ATTRACTION));
		persist(placeRepository, TestData.place(casablanca, "Stade Fan Zone", PlaceType.FAN_ZONE));
		persist(placeRepository, TestData.place(casablanca, "Casa Voyageurs", PlaceType.STATION));
		persist(placeRepository, TestData.place(rabat, "Agdal Fan Zone", PlaceType.FAN_ZONE));
	}

	private List<String> names(java.util.UUID cityId, TypeParam type) {		return placeRepository.findAll(PlaceSpecifications.of(new PlaceQuery(cityId, type)),
					Sort.by(Sort.Direction.ASC, "city.name", "name"))
				.stream().map(Place::getName).toList();
	}

	@Test
	void cityFilterAlone() {
		assertThat(names(casablanca.getId(), null)).containsExactly("Casa Voyageurs", "Old Medina", "Stade Fan Zone");
	}

	@Test
	void typeAlone() {
		// city.name then name: Casablanca's fan zone first, Rabat's second.
		assertThat(names(null, TypeParam.of("FAN_ZONE"))).containsExactly("Stade Fan Zone", "Agdal Fan Zone");
	}

	@Test
	void combinedCityAndType() {
		assertThat(names(casablanca.getId(), TypeParam.of("ATTRACTION"))).containsExactly("Old Medina");
	}

	@Test
	void allNullsReturnsEveryRowInStableOrder() {
		// city.name first: all Casablanca rows, then Rabat; name within city.
		assertThat(names(null, null)).containsExactly("Casa Voyageurs", "Old Medina", "Stade Fan Zone", "Agdal Fan Zone");
	}

	@Test
	void noMatchYieldsEmptyResult() {
		assertThat(names(casablanca.getId(), TypeParam.of("EVENT"))).isEmpty();
	}
}
