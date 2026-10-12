package ma.wcupatlas.modules.cities.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import ma.wcupatlas.modules.CatalogDataJpaTest;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * T7.1 — city repository basics against real Postgres 17: pagination
 * metadata, the controller's sort whitelist fields ({@code name, slug,
 * stadiumName}) and unknown-id behaviour (empty Optional → 404 upstream).
 */
class CityRepositoryTest extends CatalogDataJpaTest {

	@Autowired
	private CityRepository cityRepository;

	@BeforeEach
	void seed() {
		persist(cityRepository, TestData.city("Marrakech", "marrakech"));
		persist(cityRepository, TestData.city("Agadir", "agadir"));
		persist(cityRepository, TestData.city("Fes", "fes"));
	}

	@Test
	void paginationSplitsAndCounts() {
		Page<City> page0 = cityRepository.findAll(PageRequest.of(0, 2));
		assertThat(page0.getContent()).hasSize(2);
		assertThat(page0.getTotalElements()).isEqualTo(3);
		assertThat(page0.getTotalPages()).isEqualTo(2);

		Page<City> page1 = cityRepository.findAll(PageRequest.of(1, 2));
		assertThat(page1.getContent()).hasSize(1);
	}

	@Test
	void sortsOnEveryWhitelistedField() {
		List<City> byName = cityRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
		assertThat(byName).extracting(City::getName).containsExactly("Agadir", "Fes", "Marrakech");

		List<City> bySlug = cityRepository.findAll(Sort.by(Sort.Direction.ASC, "slug"));
		assertThat(bySlug).extracting(City::getSlug).containsExactly("agadir", "fes", "marrakech");

		List<City> byStadium = cityRepository.findAll(Sort.by(Sort.Direction.ASC, "stadiumName"));
		assertThat(byStadium).extracting(City::getStadiumName)
				.containsExactly("Stadium Agadir", "Stadium Fes", "Stadium Marrakech");
	}

	@Test
	void unknownIdYieldsEmptyOptional() {
		assertThat(cityRepository.findById(java.util.UUID.randomUUID())).isEmpty();
	}
}
