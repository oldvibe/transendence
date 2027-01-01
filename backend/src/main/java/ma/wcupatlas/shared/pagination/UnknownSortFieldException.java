package ma.wcupatlas.shared.pagination;

import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/**
 * Sort field outside the endpoint whitelist → 400 VALIDATION_ERROR
 * (the API contract: unknown filter/sort values never yield empty results).
 */
public class UnknownSortFieldException extends BusinessException {

	public UnknownSortFieldException(String sort) {
		super(ErrorCode.INVALID_SORT_FIELD, LocalizedMessage.of("error.validation.unknownSortField", sort));
	}
}
