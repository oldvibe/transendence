package ma.wcupatlas.shared.pagination;

import java.util.Locale;
import java.util.Map;
import ma.wcupatlas.shared.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Shared-kernel helper for the frozen list contract (docs/api-conventions.md):
 * page defaults 0, size defaults 20 with max 100 (silently clamped),
 * sort limited to a per-endpoint whitelist → unknown field = 400
 * VALIDATION_ERROR via {@link UnknownSortFieldException}.
 *
 * <p>Canonical since the 2026-10-03 kernel swap — previously M3-local under
 * {@code modules/pagination} (same class, mechanical package rename).
 */
public final class WebPageables {

	/** Contract: max size = 100, silently clamped (api-conventions.md). */
	public static final int MAX_SIZE = 100;

	private WebPageables() {
	}

	/**
	 * @param sort         raw {@code field,asc|desc} param (optional)
	 * @param allowedSorts property whitelist — names must match DTO properties
	 *                     that the endpoint's DTO mapping actually sorts on
	 */
	public static Pageable of(int page, int size, String sort, String... allowedSorts) {
		validatePage(page);
		int clampedSize = clampSize(size);
		Sort springSort = toSort(sort, allowedSorts);
		return PageRequest.of(page, clampedSize, springSort);
	}

	/** Contract sort whitelist — unknown field → 400, never silently ignored. */
	private static Sort toSort(String sort, String... allowedSorts) {
		if (sort == null || sort.isBlank()) {
			return Sort.unsorted();
		}
		String[] parts = sort.split(",", -1);
		String field = parts[0].trim();
		for (String allowed : allowedSorts) {
			if (allowed.equalsIgnoreCase(field)) {
				return Sort.by(parseDirection(parts), allowed);
			}
		}
		throw new UnknownSortFieldException(sort);
	}

	/**
	 * Variant for endpoints whose frozen contract sort keys differ from entity
	 * property names (api-conventions.md whitelists {@code price},
	 * {@code rating_avg}, {@code distance_km} — snake_case; entities use
	 * camelCase). Keys = contract names, values = entity properties the DTO
	 * mapping actually reflects; unknown key → 400.
	 */
	public static Pageable ofAliased(int page, int size, String sort, Map<String, String> allowedSorts) {
		validatePage(page);
		int clampedSize = clampSize(size);
		return PageRequest.of(page, clampedSize, toAliasedSort(sort, allowedSorts));
	}

	private static Sort toAliasedSort(String sort, Map<String, String> allowed) {
		if (sort == null || sort.isBlank()) {
			return Sort.unsorted();
		}
		String[] parts = sort.split(",", -1);
		String property = allowed.get(parts[0].trim().toLowerCase(Locale.ROOT));
		if (property == null) {
			throw new UnknownSortFieldException(sort);
		}
		return Sort.by(parseDirection(parts), property);
	}

	private static void validatePage(int page) {
		if (page < 0) {
			throw new BusinessException("page: must be >= 0");
		}
	}

	private static int clampSize(int size) {
		return Math.min(Math.max(size, 1), MAX_SIZE);
	}

	private static Sort.Direction parseDirection(String[] parts) {
		if (parts.length == 1) {
			return Sort.Direction.ASC;
		}
		if (parts.length != 2) {
			throw new BusinessException("sort: expected field,asc or field,desc");
		}
		return switch (parts[1].trim().toLowerCase(Locale.ROOT)) {
			case "asc" -> Sort.Direction.ASC;
			case "desc" -> Sort.Direction.DESC;
			default -> throw new BusinessException("sort: direction must be asc or desc");
		};
	}
}
