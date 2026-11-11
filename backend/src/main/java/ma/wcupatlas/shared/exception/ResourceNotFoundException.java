package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * Unknown id/resource → 404 NOT_FOUND in the standard error shape
 * (docs/api-conventions.md). The {@code (resource, id)} form keeps the stable
 * message format {@code "<resource> not found: <uuid>"} used across M3.
 */
public class ResourceNotFoundException extends LocalizedApiException {

	public ResourceNotFoundException(String resource, UUID id) {
		super(LocalizedMessage.of("error.notFound.resource", resource, id));
	}

	public ResourceNotFoundException(String message) {
		super(message);
	}

	public ResourceNotFoundException(LocalizedMessage message) {
		super(message);
	}
}
