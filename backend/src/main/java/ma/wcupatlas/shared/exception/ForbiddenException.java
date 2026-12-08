package ma.wcupatlas.shared.exception;

public class ForbiddenException extends RuntimeException {
    private final ErrorCode code;

    public ForbiddenException(String message) {
        super(message);
        this.code = ErrorCode.FORBIDDEN;
    }

    public ForbiddenException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
