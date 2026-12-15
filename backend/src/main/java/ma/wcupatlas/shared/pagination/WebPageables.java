package ma.wcupatlas.shared.pagination;

import java.util.ArrayList;
import java.util.List;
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
		int clampedSize = clampSize(size);
		validatePage(page, clampedSize);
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
	 * Variant for endpoints whose public sort keys differ from entity property
	 * names (e.g. {@code distanceToStadiumKm} → {@code distanceKm}).
	 *
	 * @param allowedSorts lower-cased public key → entity property; a key that
	 *                     is not listed → 400
	 */
	public static Pageable ofAliased(int page, int size, String sort, Map<String, String> allowedSorts) {
		int clampedSize = clampSize(size);
		validatePage(page, clampedSize);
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

	/**
	 * Makes paging deterministic: without a unique last sort key, PostgreSQL may
	 * return rows with equal values in a different order for each page, so a
	 * row can be repeated or skipped.
	 *
	 * <p>Adds {@code id} as the last key. An unsorted request falls back to
	 * creation order. Missing values (e.g. a hotel without stars) always come
	 * last, also for {@code desc}, where PostgreSQL would put them first.
	 *
	 * @param pageable page request for an entity that extends {@code AuditableEntity}
	 */
	public static Pageable withStableOrder(Pageable pageable) {
		Sort requested = pageable.getSortOr(Sort.by("createdAt"));
		List<Sort.Order> orders = new ArrayList<>();
		for (Sort.Order order : requested) {
			orders.add(order.nullsLast());
		}
		orders.add(Sort.Order.asc("id"));
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
	}

	/**
	 * Rejects negative pages, and pages so high that the row offset no longer
	 * fits the {@code int} Spring Data needs, with a 400 INVALID_PAGE.
	 */
	private static void validatePage(int page, int size) {
		if (page < 0) {
			throw new BusinessException(ErrorCode.INVALID_PAGE, "Page number must be zero or higher.");
		}
		if ((long) page * size > Integer.MAX_VALUE) {
			throw new BusinessException(ErrorCode.INVALID_PAGE, "Page number is too high.");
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
