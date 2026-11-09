package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * Missing resource → 404 {@link ErrorCode#NOT_FOUND} via
 * {@link GlobalExceptionHandler}. Throw this instead of returning {@code null}
 * or an empty page for an unknown id. The resource/id constructor preserves
 * the stable catalog message format.
 */
public class ResourceNotFoundException extends RuntimeException {

	private final String resource;
	private final UUID resourceId;

	public ResourceNotFoundException(String resource, UUID id) {
		super("%s not found: %s".formatted(resource, id));
		this.resource = resource;
		this.resourceId = id;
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
}
