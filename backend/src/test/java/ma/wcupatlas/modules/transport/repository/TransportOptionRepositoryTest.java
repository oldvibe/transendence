package ma.wcupatlas.modules.transport.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import ma.wcupatlas.modules.CatalogDataJpaTest;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.dto.TransportQuery.ModeParam;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import ma.wcupatlas.modules.transport.service.TransportSpecifications;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;

/**
 * T7.1 — transport filter specifications against real Postgres 17 (T6.2
 * contract: list-only, filters cityId + mode, stable city+name order).
 */
class TransportOptionRepositoryTest extends CatalogDataJpaTest {

	@Autowired
	private TransportOptionRepository transportRepository;
	@Autowired
	private CityRepository cityRepository;

	private City casablanca;
	private City rabat;

	@BeforeEach
	void seed() {
		casablanca = persist(cityRepository, TestData.city("Casablanca", "casablanca"));
		rabat = persist(cityRepository, TestData.city("Rabat", "rabat"));

		persist(transportRepository, TestData.transport(casablanca, "Tram T1", TransportMode.TRAM, "Hub", "Stadium", "4.00", 15));
		persist(transportRepository, TestData.transport(casablanca, "Bus 800", TransportMode.BUS, "Hub", "Stadium", "5.00", 30));
		persist(transportRepository, TestData.transport(casablanca, "Walk Corniche", TransportMode.WALKING, "Corniche", "Stadium", "0.00", 25));
		persist(transportRepository, TestData.transport(rabat, "Tram R2", TransportMode.TRAM, "Agdal", "Stadium", "4.00", 12));
	}

	private List<String> names(java.util.UUID cityId, ModeParam mode) {		return transportRepository.findAll(TransportSpecifications.of(new TransportQuery(cityId, mode)),
					Sort.by(Sort.Direction.ASC, "city.name", "name"))
				.stream().map(TransportOption::getName).toList();
	}

	@Test
	void cityFilterAlone() {
		assertThat(names(casablanca.getId(), null)).containsExactly("Bus 800", "Tram T1", "Walk Corniche");
	}

	@Test
	void modeAlone() {
		// city.name then name: Casablanca's tram first, Rabat's second.
		assertThat(names(null, ModeParam.of("TRAM"))).containsExactly("Tram T1", "Tram R2");
	}

	@Test
	void combinedCityAndMode() {
		assertThat(names(casablanca.getId(), ModeParam.of("BUS"))).containsExactly("Bus 800");
	}

	@Test
	void allNullsReturnsEveryRowInStableOrder() {
		// city.name first: all Casablanca rows, then Rabat; name within city.
		assertThat(names(null, null)).containsExactly("Bus 800", "Tram T1", "Walk Corniche", "Tram R2");
	}

	@Test
	void noMatchYieldsEmptyResult() {
		assertThat(names(casablanca.getId(), ModeParam.of("TRAIN"))).isEmpty();
	}

	@Test
	void walkRowsArePriceZero() {
		List<TransportOption> walks = transportRepository.findAll(
				TransportSpecifications.of(new TransportQuery(null, ModeParam.of("WALKING"))));
		assertThat(walks).hasSize(1);
		assertThat(walks.get(0).getPrice()).isEqualByComparingTo("0.00");
	}
}
