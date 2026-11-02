package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * Unknown id/resource → 404 NOT_FOUND in the standard error shape
 * (docs/api-conventions.md). The {@code (resource, id)} form keeps the stable
 * message format {@code "<resource> not found: <uuid>"} used across M3.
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
