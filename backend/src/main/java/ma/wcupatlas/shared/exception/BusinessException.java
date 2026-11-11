package ma.wcupatlas.shared.exception;

/**
 * Domain rule violation → 400 VALIDATION_ERROR in the standard error shape
 * (docs/api-conventions.md). Localized messages preserve the same English
 * text for clients that do not send an {@code Accept-Language} header.
 */
public class BusinessException extends LocalizedApiException {

	public BusinessException(String message) {
		super(message);
	}

	public BusinessException(LocalizedMessage message) {
		super(message);
	}
}
