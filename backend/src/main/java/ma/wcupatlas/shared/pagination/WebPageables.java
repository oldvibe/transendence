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

public final class WebPageables {

	public static final int DEFAULT_SIZE = 20;

	public static final int MAX_SIZE = 100;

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

	public static Pageable ofAliased(int page, int size, String sort, Map<String, String> allowedSorts) {
		int clampedSize = clampSize(size);
		validatePage(page, clampedSize);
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

	public static Pageable withStableOrder(Pageable pageable) {
		Sort requested = pageable.getSortOr(Sort.by("createdAt"));
		List<Sort.Order> orders = new ArrayList<>();
		for (Sort.Order order : requested) {
			orders.add(order.nullsLast());
		}
		orders.add(Sort.Order.asc("id"));
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
	}

	private static void validatePage(int page, int size) {
		if (page < 0) {
			throw new BusinessException(ErrorCode.INVALID_PAGE, "Page number must be zero or higher.");
		}
		if ((long) page * size > Integer.MAX_VALUE) {
			throw new BusinessException(ErrorCode.INVALID_PAGE, "Page number is too high.");
		}
	}

	private static int clampSize(int size) {
		return Math.min(Math.max(size, MIN_SIZE), MAX_SIZE);
	}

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
