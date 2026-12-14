package ma.wcupatlas.shared.pagination;

import java.util.Locale;
import java.util.Map;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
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
 * job — no custom slicing/counting. Invalid pages and sort directions use the
 * standard {@link BusinessException} validation response.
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
		validatePage(page);
		int clampedSize = clampSize(size);
		Sort springSort = toSort(sort, allowedSorts);
		return PageRequest.of(page, clampedSize, springSort);
	}

	/**
	 * Parses {@code field[,asc|desc]} against a whitelist of property names
	 * (case-insensitive). Blank → unsorted; unknown field → 400, never silently ignored.
	 */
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

	/**
	 * Parses {@code key[,asc|desc]} where the key is looked up lower-cased in
	 * {@code allowed} (public key → entity property). Blank → unsorted; unknown key → 400.
	 */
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

	/** Rejects negative page indexes with a 400 INVALID_PAGE. */
	private static void validatePage(int page) {
		if (page < 0) {
			throw new BusinessException(ErrorCode.INVALID_PAGE, "Page number must be zero or higher.");
		}
	}

	/** Clamps the requested size into {@code [MIN_SIZE, MAX_SIZE]} instead of rejecting it. */
	private static int clampSize(int size) {
		return Math.min(Math.max(size, MIN_SIZE), MAX_SIZE);
	}

	/**
	 * Reads the optional direction part of a split sort value: missing → ASC,
	 * {@code asc}/{@code desc} (any case) → that direction, anything else or
	 * extra commas → 400 INVALID_SORT.
	 */
	private static Sort.Direction parseDirection(String[] parts) {
		if (parts.length == 1) {
			return Sort.Direction.ASC;
		}
		if (parts.length != 2) {
			throw new BusinessException(ErrorCode.INVALID_SORT, "Use a sort value like field,asc or field,desc.");
		}
		return switch (parts[1].trim().toLowerCase(Locale.ROOT)) {
			case "asc" -> Sort.Direction.ASC;
			case "desc" -> Sort.Direction.DESC;
			default -> throw new BusinessException(ErrorCode.INVALID_SORT, "Choose ascending or descending sort order.");
		};
	}
}
