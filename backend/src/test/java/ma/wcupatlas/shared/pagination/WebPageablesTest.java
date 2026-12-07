package ma.wcupatlas.shared.pagination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import ma.wcupatlas.shared.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class WebPageablesTest {

	@Test
	void rejectsNegativePagesAsClientValidationErrors() {
		assertThatThrownBy(() -> WebPageables.of(-1, 20, null, "name"))
				.isInstanceOf(BusinessException.class)
				.hasMessage("Page number must be zero or higher.");
	}

	@Test
	void rejectsInvalidAndOverSpecifiedSortDirections() {
		assertThatThrownBy(() -> WebPageables.of(0, 20, "name,sideways", "name"))
				.isInstanceOf(BusinessException.class)
				.hasMessage("Choose ascending or descending sort order.");
		assertThatThrownBy(() -> WebPageables.of(0, 20, "name,desc,extra", "name"))
				.isInstanceOf(BusinessException.class)
				.hasMessage("Use a sort value like field,asc or field,desc.");
	}

	@Test
	void buildsWhitelistedRegularAndAliasedSorts() {
		Pageable byName = WebPageables.of(0, 20, "name,desc", "name");
		assertThat(byName.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);

		Pageable byPrice = WebPageables.ofAliased(0, 500, "PRICE,asc", Map.of("price", "pricePerNight"));
		assertThat(byPrice.getPageSize()).isEqualTo(WebPageables.MAX_SIZE);
		assertThat(byPrice.getSort().getOrderFor("pricePerNight").getDirection()).isEqualTo(Sort.Direction.ASC);
	}
}
