package ma.wcupatlas.modules.pagination;

import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Canonical pagination helper for every paginated AtlasMatch list endpoint
 * (docs/api-conventions.md "Pagination shape"): page defaults 0, size defaults
 * 20 and is capped at 100 (silently clamped), sorting is limited to a per-endpoint
 * whitelist so an unknown field becomes a 400 VALIDATION_ERROR via
 * {@link UnknownSortFieldException} instead of a silent empty result.
 *
 * <p>Reusable across modules (cities, matches, hotels, restaurants, …): it only
 * builds a Spring Data {@link Pageable}, so repository paging stays Spring Data's
 * job — no custom slicing/counting.
 */
public final class WebPageables {

	/** Contract: default size when the client omits {@code size}. */
	public static final int DEFAULT_SIZE = 20;

	/** Contract: max size = 100, silently clamped (api-conventions.md). */
	public static final int MAX_SIZE = 100;

	/** Smallest page size a request can resolve to. */
	private static final int MIN_SIZE = 1;

	private WebPageables() {
	}

	/**
	 * Builds a pageable from the raw request params using contract sort names.
	 *
	 * @param page         zero-based page index; must be &gt;= 0
	 * @param size         requested page size, clamped to {@code [1, 100]}
	 * @param sort         raw {@code field,asc|desc} param (optional)
	 * @param allowedSorts property whitelist — names must match DTO properties
	 *                     that the endpoint's DTO mapping actually sorts on
	 * @throws UnknownSortFieldException when a non-blank sort field is not whitelisted
	 */
	public static Pageable of(int page, int size, String sort, String... allowedSorts) {
		requireValidPage(page);
		Sort springSort = toSort(sort, allowedSorts);
		return PageRequest.of(page, clampSize(size), springSort);
	}

	/**
	 * Variant for endpoints whose frozen contract sort keys differ from entity
	 * property names (api-conventions.md whitelists {@code price},
	 * {@code rating_avg}, {@code distance_km} — snake_case; entities use
	 * camelCase). Keys = contract names, values = entity properties the DTO
	 * mapping actually reflects; unknown key → 400.
	 *
	 * @throws UnknownSortFieldException when a non-blank sort key is not whitelisted
	 */
	public static Pageable ofAliased(int page, int size, String sort, Map<String, String> allowedSorts) {
		requireValidPage(page);
		return PageRequest.of(page, clampSize(size), toAliasedSort(sort, allowedSorts));
	}

	private static void requireValidPage(int page) {
		if (page < 0) {
			throw new IllegalArgumentException("page must be >= 0");
		}
	}

	/** Contract: max 100 / min 1, silently clamped (never rejected). */
	private static int clampSize(int size) {
		return Math.min(Math.max(size, MIN_SIZE), MAX_SIZE);
	}

	/** Contract sort whitelist — unknown field → 400, never silently ignored. */
	private static Sort toSort(String sort, String... allowedSorts) {
		if (sort == null || sort.isBlank()) {
			return Sort.unsorted();
		}
		String[] parts = sort.split(",", 2);
		String field = parts[0].trim();
		for (String allowed : allowedSorts) {
			if (allowed.equalsIgnoreCase(field)) {
				return Sort.by(directionOf(parts), allowed);
			}
		}
		throw new UnknownSortFieldException(sort);
	}

	private static Sort toAliasedSort(String sort, Map<String, String> allowed) {
		if (sort == null || sort.isBlank()) {
			return Sort.unsorted();
		}
		String[] parts = sort.split(",", 2);
		String property = allowed.get(parts[0].trim().toLowerCase());
		if (property == null) {
			throw new UnknownSortFieldException(sort);
		}
		return Sort.by(directionOf(parts), property);
	}

	/** Default direction is ascending; the second segment only takes {@code desc} literally. */
	private static Sort.Direction directionOf(String[] sortParts) {
		return (sortParts.length > 1 && "desc".equalsIgnoreCase(sortParts[1].trim()))
				? Sort.Direction.DESC
				: Sort.Direction.ASC;
	}
}
