package ma.wcupatlas.shared.exception;

public class UnauthorizedException extends LocalizedApiException {
    private final ErrorCode code;

    public UnauthorizedException(String message) {
        super(message);
        this.code = ErrorCode.UNAUTHORIZED;
    }

    public UnauthorizedException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public UnauthorizedException(ErrorCode code, LocalizedMessage message) {
        super(message);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
