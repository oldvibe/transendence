package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * Missing resource → 404 {@link ErrorCode#NOT_FOUND} via
 * {@link GlobalExceptionHandler}. Throw this instead of returning {@code null}
 * or an empty page for an unknown id. The resource/id constructor preserves
 * the stable catalog message format.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String resource, UUID id) {
		super("%s not found: %s".formatted(resource, id));
	}

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
