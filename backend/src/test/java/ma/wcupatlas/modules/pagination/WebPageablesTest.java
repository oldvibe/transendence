package ma.wcupatlas.modules.pagination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Canonical pagination helper — unit coverage for the frozen list contract
 * (docs/api-conventions.md): page 0 default, size capped at 100 (clamped, never
 * rejected), per-endpoint sort whitelist → unknown field = 400, and unsorted
 * defaults.
 */
class WebPageablesTest {

	private static final Map<String, String> ALIASES = Map.of(
			"price", "pricePerNight",
			"rating_avg", "ratingAvg",
			"distance_km", "distanceKm");

	@Test
	void contractConstantsMatchApiConventions() {
		assertThat(WebPageables.DEFAULT_SIZE).isEqualTo(20);
		assertThat(WebPageables.MAX_SIZE).isEqualTo(100);
	}

	@Test
	void defaultsToRequestedPageAndSizeWithNoSort() {
		Pageable pageable = WebPageables.of(0, WebPageables.DEFAULT_SIZE, null, "name");

		assertThat(pageable.getPageNumber()).isZero();
		assertThat(pageable.getPageSize()).isEqualTo(20);
		assertThat(pageable.getSort().isSorted()).isFalse();
	}

	@Test
	void sizeAboveCapIsSilentlyClampedToMax() {
		Pageable pageable = WebPageables.of(0, 500, null, "name");

		assertThat(pageable.getPageSize()).isEqualTo(WebPageables.MAX_SIZE);
	}

	@Test
	void sizeBelowMinimumIsClampedToOne() {
		assertThat(WebPageables.of(0, 0, null, "name").getPageSize()).isEqualTo(1);
		assertThat(WebPageables.of(0, -10, null, "name").getPageSize()).isEqualTo(1);
	}

	@Test
	void sizeAtTheCapIsKeptUnchanged() {
		assertThat(WebPageables.of(0, 100, null, "name").getPageSize()).isEqualTo(100);
	}

	@Test
	void negativePageIsRejected() {
		assertThatThrownBy(() -> WebPageables.of(-1, 20, null, "name"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("page");
	}

	@Test
	void ascIsTheDefaultDirection() {
		Sort.Order order = WebPageables.of(0, 20, "slug", "name", "slug").getSort().getOrderFor("slug");

		assertThat(order).isNotNull();
		assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
	}

	@Test
	void descSuffixFlipsTheDirection() {
		Sort.Order order = WebPageables.of(0, 20, "slug,desc", "slug").getSort().getOrderFor("slug");

		assertThat(order).isNotNull();
		assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
	}

	@Test
	void unknownDirectionFallsBackToAscending() {
		Sort.Order order = WebPageables.of(0, 20, "slug,sideways", "slug").getSort().getOrderFor("slug");

		assertThat(order).isNotNull();
		assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
	}

	@Test
	void whitelistMatchIsCaseInsensitiveAndSortsOnTheWhitelistedName() {
		Sort.Order order = WebPageables.of(0, 20, "SLUG", "slug").getSort().getOrderFor("slug");

		assertThat(order).isNotNull();
	}

	@Test
	void unknownSortFieldIsRejected() {
		assertThatThrownBy(() -> WebPageables.of(0, 20, "stars", "name", "slug"))
				.isInstanceOf(UnknownSortFieldException.class)
				.hasMessageContaining("stars");
	}

	@Test
	void blankSortLeavesResultsUnsorted() {
		assertThat(WebPageables.of(0, 20, "  ", "name").getSort().isSorted()).isFalse();
	}

	@Test
	void aliasedSortTranslatesContractKeyToEntityProperty() {
		Sort.Order order = WebPageables.ofAliased(0, 20, "rating_avg,desc", ALIASES)
				.getSort().getOrderFor("ratingAvg");

		assertThat(order).isNotNull();
		assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
	}

	@Test
	void aliasedSortKeyIsCaseInsensitive() {
		Sort.Order order = WebPageables.ofAliased(0, 20, "PRICE", ALIASES)
				.getSort().getOrderFor("pricePerNight");

		assertThat(order).isNotNull();
		assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
	}

	@Test
	void aliasedUnknownSortKeyIsRejected() {
		assertThatThrownBy(() -> WebPageables.ofAliased(0, 20, "stars", ALIASES))
				.isInstanceOf(UnknownSortFieldException.class)
				.hasMessageContaining("stars");
	}

	@Test
	void aliasedBlankSortLeavesResultsUnsorted() {
		assertThat(WebPageables.ofAliased(0, 20, null, ALIASES).getSort().isSorted()).isFalse();
	}

	@Test
	void aliasedClampsSizeAndRejectsNegativePage() {
		assertThat(WebPageables.ofAliased(0, 500, null, ALIASES).getPageSize()).isEqualTo(100);
		assertThatThrownBy(() -> WebPageables.ofAliased(-1, 20, null, ALIASES))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
