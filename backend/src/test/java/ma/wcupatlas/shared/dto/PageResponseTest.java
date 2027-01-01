package ma.wcupatlas.shared.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseTest {

	@Test
	void fromCopiesContentAndMetadata() {
		var page = new PageImpl<>(List.of("Casablanca", "Rabat"), PageRequest.of(0, 2), 5);

		PageResponse<String> response = PageResponse.from(page);

		assertThat(response.content()).containsExactly("Casablanca", "Rabat");
		assertThat(response.page()).isZero();
		assertThat(response.size()).isEqualTo(2);
		assertThat(response.totalElements()).isEqualTo(5);
		assertThat(response.totalPages()).isEqualTo(3);
	}

	@Test
	void fromPreservesRequestedPageAndSizeOnLaterPages() {
		var page = new PageImpl<>(List.of("Fes"), PageRequest.of(1, 5), 6);

		PageResponse<String> response = PageResponse.from(page);

		assertThat(response.page()).isEqualTo(1);
		assertThat(response.size()).isEqualTo(5);
		assertThat(response.totalElements()).isEqualTo(6);
		assertThat(response.totalPages()).isEqualTo(2);
	}

	@Test
	void fromEmptyPageReportsZeroTotalsAndKeepsPageAndSize() {
		var page = new PageImpl<String>(List.of(), PageRequest.of(0, 20), 0);

		PageResponse<String> response = PageResponse.from(page);

		assertThat(response.content()).isEmpty();
		assertThat(response.page()).isZero();
		assertThat(response.size()).isEqualTo(20);
		assertThat(response.totalElements()).isZero();
		assertThat(response.totalPages()).isZero();
	}

	@Test
	void fromPagePastTheEndIsEmptyButKeepsTotals() {
		var page = new PageImpl<String>(List.of(), PageRequest.of(2, 20), 25);

		PageResponse<String> response = PageResponse.from(page);

		assertThat(response.content()).isEmpty();
		assertThat(response.page()).isEqualTo(2);
		assertThat(response.size()).isEqualTo(20);
		assertThat(response.totalElements()).isEqualTo(25);
		assertThat(response.totalPages()).isEqualTo(2);
	}

	@Test
	void emptyFactoryProducesTheFrozenShape() {
		PageResponse<String> response = PageResponse.empty(0, 20);

		assertThat(response.content()).isEmpty();
		assertThat(response.page()).isZero();
		assertThat(response.size()).isEqualTo(20);
		assertThat(response.totalElements()).isZero();
		assertThat(response.totalPages()).isZero();
	}

	@Test
	void emptyFactoryKeepsRequestedPageAndSize() {
		PageResponse<String> response = PageResponse.empty(3, 5);

		assertThat(response.page()).isEqualTo(3);
		assertThat(response.size()).isEqualTo(5);
	}
}
