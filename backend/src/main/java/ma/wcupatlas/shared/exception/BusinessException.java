package ma.wcupatlas.shared.exception;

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
