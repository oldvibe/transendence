package ma.wcupatlas.shared.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Shared pagination envelope returned by every paginated list endpoint —
 * frozen shape from the API contract ("Pagination shape"):
 * {@code { content, page, size, totalElements, totalPages }}.
 *
 * <p>Spring Data remains the single source of truth for paging/counting:
 * services read a {@link Page} and wrap it with {@link #from(Page)}. Do not
 * re-implement counting or slicing here. The shape is contract-frozen — announce
 * any change before merging.
 *
 * @param content       the page's items, already mapped to DTOs (never entities)
 * @param page          zero-based page index
 * @param size          requested page size (already clamped by the caller)
 * @param totalElements total number of matching elements across all pages
 * @param totalPages    total number of pages
 */
public record PageResponse<T>(
		List<T> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static <T> PageResponse<T> from(Page<T> page) {
		return new PageResponse<>(
				page.getContent(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages());
	}

	public static <T> PageResponse<T> empty(int page, int size) {
		return new PageResponse<>(List.of(), page, size, 0L, 0);
	}
}
