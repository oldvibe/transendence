package ma.wcupatlas.shared.exception;

public class ConflictException extends LocalizedApiException {
    private final ErrorCode code;

    public ConflictException(String message) {
        super(message);
        this.code = ErrorCode.CONFLICT;
    }

    public ConflictException(LocalizedMessage message) {
        super(message);
        this.code = ErrorCode.CONFLICT;
    }

    public ConflictException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ConflictException(ErrorCode code, LocalizedMessage message) {
        super(message);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
