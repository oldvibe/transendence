package ma.wcupatlas.shared.exception;

import java.util.UUID;

/**
 * STUB — owned by the shared-kernel member (M1/M2). Replace when canonical
 * version lands on main.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String resource, UUID id) {
		super("%s not found: %s".formatted(resource, id));
	}

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
