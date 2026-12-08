package ma.wcupatlas.shared.exception;

public class InvalidTokenException extends RuntimeException {
    private final ErrorCode code;

    public InvalidTokenException(String message) {
        super(message);
        this.code = ErrorCode.INVALID_TOKEN;
    }

    public InvalidTokenException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
