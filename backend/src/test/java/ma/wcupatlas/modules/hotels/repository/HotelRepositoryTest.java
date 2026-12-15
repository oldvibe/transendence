package ma.wcupatlas.modules.hotels.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import ma.wcupatlas.modules.CatalogDataJpaTest;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.dto.HotelQuery;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.service.HotelSpecifications;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * T7.1 — hotel filter specifications against real Postgres 17: each filter
 * alone, combined, all-nulls, pagination, sort, empty. Fixtures use the
 * rating/distance/price boundaries the V2 CHECKs allow.
 */
class HotelRepositoryTest extends CatalogDataJpaTest {

	@Autowired
	private HotelRepository hotelRepository;
	@Autowired
	private CityRepository cityRepository;

	private City casablanca;
	private City rabat;

	@BeforeEach
	void seed() {
		casablanca = persist(cityRepository, TestData.city("Casablanca", "casablanca"));
		rabat = persist(cityRepository, TestData.city("Rabat", "rabat"));

		persist(hotelRepository, TestData.hotel(casablanca, "Grand Atlas", HotelType.HOTEL, 5, "500.00", "4.50", "1.00"));
		persist(hotelRepository, TestData.hotel(casablanca, "Riad Zitoun", HotelType.RIAD, 3, "800.00", "3.80", "5.00"));
		persist(hotelRepository, TestData.hotel(casablanca, "Backpack Inn", HotelType.HOSTEL, null, "120.00", "4.20", "12.00"));
		persist(hotelRepository, TestData.hotel(casablanca, "Sea Flat", HotelType.APARTMENT, null, "300.00", "4.20", "3.50"));
		persist(hotelRepository, TestData.hotel(rabat, "Kasbah Suites", HotelType.HOTEL, 4, "999.99", "4.90", "2.00"));
	}

	private List<String> names(HotelQuery query) {
		return hotelRepository.findAll(HotelSpecifications.of(query)).stream()
				.map(Hotel::getName).sorted().toList();
	}

	@Test
	void cityFilterAlone() {
		var result = names(HotelQuery.of(casablanca.getId(), null, null, null, null, null));
		assertThat(result).containsExactly("Backpack Inn", "Grand Atlas", "Riad Zitoun", "Sea Flat");
	}

	@Test
	void minStarsAlone() {
		var result = names(HotelQuery.of(null, null, null, 4, null, null));
		// Unrated rows (stars NULL) must be excluded, not kept.
		assertThat(result).containsExactly("Grand Atlas", "Kasbah Suites");
	}

	@Test
	void minPriceAlone() {
		// 500.00, 800.00 and 999.99 are all >= 500.
		var result = names(HotelQuery.of(null, new BigDecimal("500"), null, null, null, null));
		assertThat(result).containsExactly("Grand Atlas", "Kasbah Suites", "Riad Zitoun");
	}

	@Test
	void maxPriceAlone() {
		var result = names(HotelQuery.of(null, null, new BigDecimal("300"), null, null, null));
		assertThat(result).containsExactly("Backpack Inn", "Sea Flat");
	}

	@Test
	void minRatingAlone() {
		var result = names(HotelQuery.of(null, null, null, null, new BigDecimal("4.30"), null));
		assertThat(result).containsExactly("Grand Atlas", "Kasbah Suites");
	}

	@Test
	void maxDistanceKmAlone() {
		// 1.00, 2.00 and 3.50 km are all <= 4.
		var result = names(HotelQuery.of(null, null, null, null, null, new BigDecimal("4")));
		assertThat(result).containsExactly("Grand Atlas", "Kasbah Suites", "Sea Flat");
	}

	@Test
	void combinedFilters() {
		var result = names(HotelQuery.of(casablanca.getId(), null, new BigDecimal("400"),
				null, new BigDecimal("4"), new BigDecimal("5")));
		assertThat(result).containsExactly("Sea Flat");
	}

	@Test
	void allNullsReturnsEveryRowInBothCities() {
		assertThat(names(HotelQuery.of(null, null, null, null, null, null))).hasSize(5);
	}

	@Test
	void noMatchYieldsEmptyResult() {
		var result = hotelRepository
				.findAll(HotelSpecifications.of(HotelQuery.of(null, new BigDecimal("100000"), null, null, null, null)));
		assertThat(result).isEmpty();
	}

	@Test
	void boundsAreInclusive() {
		var atMinPrice = names(HotelQuery.of(null, new BigDecimal("500.00"), null, null, null, null));
		assertThat(atMinPrice).contains("Grand Atlas");

		var atMinRating = names(HotelQuery.of(null, null, null, null, new BigDecimal("4.20"), null));
		// 4.20, 4.50 and 4.90 are all >= 4.20 — only Riad Zitoun (3.80) drops out.
		assertThat(atMinRating).containsExactly("Backpack Inn", "Grand Atlas", "Kasbah Suites", "Sea Flat");
	}

	@Test
	void paginationSplitsAndCounts() {
		Page<Hotel> page0 = hotelRepository.findAll(
				HotelSpecifications.of(HotelQuery.of(null, null, null, null, null, null)), PageRequest.of(0, 2));
		assertThat(page0.getContent()).hasSize(2);
		assertThat(page0.getTotalElements()).isEqualTo(5);
		assertThat(page0.getTotalPages()).isEqualTo(3);

		Page<Hotel> page2 = hotelRepository.findAll(
				HotelSpecifications.of(HotelQuery.of(null, null, null, null, null, null)), PageRequest.of(2, 2));
		assertThat(page2.getContent()).hasSize(1);
	}

	@Test
	void sortContracts() {
		List<Hotel> ratingDesc = hotelRepository.findAll(
				HotelSpecifications.of(HotelQuery.of(null, null, null, null, null, null)),
				Sort.by(Sort.Direction.DESC, "ratingAvg"));
		assertThat(ratingDesc).extracting(Hotel::getName)
				.startsWith("Kasbah Suites")
				.endsWith("Riad Zitoun");

		List<Hotel> priceAsc = hotelRepository.findAll(
				HotelSpecifications.of(HotelQuery.of(null, null, null, null, null, null)),
				Sort.by(Sort.Direction.ASC, "pricePerNight"));
		assertThat(priceAsc).extracting(Hotel::getName).first().isEqualTo("Backpack Inn");
	}

	/** Unverified rows stay in the table for saved trips but never reach a list. */
	@Test
	void unlistedHotelIsLeftOutOfListsButReadableById() {
		Hotel hidden = TestData.hotel(casablanca, "Unverified", HotelType.HOTEL, 5, "500.00", "4.50", "1.00");
		hidden.setListed(false);
		persist(hotelRepository, hidden);

		assertThat(names(HotelQuery.of(casablanca.getId(), null, null, null, null, null))).doesNotContain("Unverified");
		assertThat(hotelRepository.findById(hidden.getId())).isPresent();
	}

	/** A price filter must not return hotels whose price is unknown. */
	@Test
	void hotelWithoutPriceIsStoredAndExcludedFromPriceFilters() {
		Hotel unpriced = TestData.hotel(casablanca, "No Price", HotelType.HOTEL, 5, "1.00", "4.50", "1.00");
		unpriced.setPricePerNight(null);
		persist(hotelRepository, unpriced);

		assertThat(names(HotelQuery.of(casablanca.getId(), null, null, null, null, null))).contains("No Price");
		assertThat(names(HotelQuery.of(casablanca.getId(), null, new BigDecimal("100000"), null, null, null))).doesNotContain("No Price");
	}
}
