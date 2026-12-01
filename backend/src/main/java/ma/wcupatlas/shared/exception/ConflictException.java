package ma.wcupatlas.shared.exception;

public class ConflictException extends LocalizedApiException {
    public ConflictException(String message) {
        super(message);
    }

    public ConflictException(LocalizedMessage message) {
        super(message);
    }
}
