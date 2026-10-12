package ma.wcupatlas.shared.exception;

/**
 * Domain rule violation → 400 VALIDATION_ERROR in the standard error shape
 * (docs/api-conventions.md). Message strings are contract-stable and
 * test-asserted — e.g. {@code minRating: must be between 0 and 5}.
 */
public class BusinessException extends RuntimeException {

	public BusinessException(String message) {
		super(message);
	}
}
