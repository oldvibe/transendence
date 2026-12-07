package ma.wcupatlas.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Stable, machine-readable error codes from docs/api-conventions.md ("Error
 * shape"). The frontend switches on {@link #name()} — never rename or remove a
 * value; add-only if the contract ever grows.
 *
 * <p>The six contract codes are {@code VALIDATION_ERROR}, {@code UNAUTHORIZED},
 * {@code FORBIDDEN}, {@code NOT_FOUND}, {@code CONFLICT}, and
 * {@code INTERNAL_ERROR}. The two protocol-level codes at the end cover
 * framework errors (wrong HTTP method / unsupported content type) so every
 * response still uses the shared error model.
 */
public enum ErrorCode {

	VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
	INVALID_TOKEN(HttpStatus.UNAUTHORIZED),
	FORBIDDEN(HttpStatus.FORBIDDEN),
	NOT_FOUND(HttpStatus.NOT_FOUND),
	CONFLICT(HttpStatus.CONFLICT),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
	PAYLOAD_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE),
	UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE);

	private final HttpStatus status;

	ErrorCode(HttpStatus status) {
		this.status = status;
	}

	/** HTTP status that always accompanies this code. */
	public HttpStatus status() {
		return status;
	}
}
