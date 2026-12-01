package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * Missing resource → 404 {@link ErrorCode#NOT_FOUND} via
 * {@link GlobalExceptionHandler}. Throw this instead of returning {@code null}
 * or an empty page for an unknown id. The resource/id constructor preserves
 * the stable catalog message format.
 */
public class ResourceNotFoundException extends LocalizedApiException {

	public ResourceNotFoundException(String resource, UUID id) {
		super(LocalizedMessage.of("error.notFound.resource", resource, id));
	}

	public ResourceNotFoundException(String message) {
		super(message);
		this.resource = null;
		this.resourceId = null;
	}

	public String getResource() {
		return resource;
	}

	public UUID getResourceId() {
		return resourceId;
	}

	public ResourceNotFoundException(LocalizedMessage message) {
		super(message);
	}

	public ResourceNotFoundException(LocalizedMessage message) {
		super(message);
	}
}
