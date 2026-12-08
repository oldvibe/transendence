package ma.wcupatlas.shared.exception;

/**
 * Domain rule violation → 400 VALIDATION_ERROR in the standard error shape
 * (docs/api-conventions.md). Localized messages preserve the same English
 * text for clients that do not send an {@code Accept-Language} header.
 */
public class BusinessException extends LocalizedApiException {

	private final ErrorCode code;

	public BusinessException(String message) {
		super(message);
		this.code = ErrorCode.VALIDATION_ERROR;
	}

	public BusinessException(LocalizedMessage message) {
		super(message);
		this.code = ErrorCode.VALIDATION_ERROR;
	}

	public BusinessException(ErrorCode code, String message) {
		super(message);
		this.code = code;
	}

	public BusinessException(ErrorCode code, LocalizedMessage message) {
		super(message);
		this.code = code;
	}

	public ErrorCode getCode() {
		return code;
	}
}
