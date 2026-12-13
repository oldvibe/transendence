package ma.wcupatlas.shared.pagination;

import ma.wcupatlas.shared.exception.BusinessException;

/**
 * Sort field outside the endpoint whitelist → 400 VALIDATION_ERROR
 * (docs/api-conventions.md: unknown filter/sort values never yield empty results).
 */
public class UnknownSortFieldException extends BusinessException {

	public UnknownSortFieldException(String sort) {
		super(ma.wcupatlas.shared.exception.ErrorCode.INVALID_SORT_FIELD,
			ma.wcupatlas.shared.exception.LocalizedMessage.of("error.validation.unknownSortField", sort));
	}
}
