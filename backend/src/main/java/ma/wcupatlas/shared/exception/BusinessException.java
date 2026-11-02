package ma.wcupatlas.shared.exception;

/**
 * Business-rule violation surfaced as a standard API error by
 * {@link GlobalExceptionHandler}. Defaults to {@link ErrorCode#VALIDATION_ERROR}
 * (the catalog's invalid filters/sort fields); pass a different code for
 * conflict or other domain errors. Message strings remain contract-stable.
 */
public class BusinessException extends RuntimeException {

	private final ErrorCode code;

	public BusinessException(String message) {
		this(ErrorCode.VALIDATION_ERROR, message);
	}

	public BusinessException(ErrorCode code, String message) {
		super(message);
		this.code = code;
	}

	/** Code that determines the response's HTTP status and {@code code} field. */
	public ErrorCode getCode() {
		return code;
	}
}
