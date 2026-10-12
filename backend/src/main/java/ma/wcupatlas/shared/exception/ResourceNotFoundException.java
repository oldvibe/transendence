package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * Unknown id/resource → 404 NOT_FOUND in the standard error shape
 * (docs/api-conventions.md). The {@code (resource, id)} form keeps the stable
 * message format {@code "<resource> not found: <uuid>"} used across M3.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String resource, UUID id) {
		super("%s not found: %s".formatted(resource, id));
	}

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
