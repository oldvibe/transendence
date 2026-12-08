package ma.wcupatlas.shared.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * Canonical error body returned by every endpoint — frozen shape from
 * docs/api-conventions.md ("Error shape"):
 *
 * <pre>{@code
 * {
 *   "success": false,
 *   "timestamp": "2026-06-14T18:00:00Z",
 *   "status": 400,
 *   "code": "VALIDATION_ERROR",
 *   "message": "Invalid request",
 *   "path": "/api/v1/cities",
 *   "fieldErrors": { "name": "must not be blank" }
 * }
 * }</pre>
 *
 * <p>{@code fieldErrors} is present only for {@link ErrorCode#VALIDATION_ERROR}
 * (the component is omitted from JSON when {@code null}). Timestamps are
 * rendered in UTC by {@code JacksonConfig}.
 *
 * <p>Produced exclusively by {@link GlobalExceptionHandler}; controllers must
 * never hand-roll an error response.
 *
 * @param timestamp   when the error was produced, UTC
 * @param status      HTTP status code, always matching {@code code}
 * @param code        stable machine-readable code the frontend switches on
 * @param message     human-readable summary, safe to display
 * @param path        request URI that produced the error
 * @param fieldErrors per-field validation messages, {@code null} for non-validation errors
 */
public record ApiError(
		boolean success,
		OffsetDateTime timestamp,
		int status,
		ErrorCode code,
		String message,
		String path,
		@JsonInclude(JsonInclude.Include.NON_NULL) Map<String, String> fieldErrors) {

	/** Error without per-field details. */
	public static ApiError of(ErrorCode code, String message, String path) {
		return of(code, message, path, null);
	}

	/** Error with per-field details (use for {@link ErrorCode#VALIDATION_ERROR}). */
	public static ApiError of(ErrorCode code, String message, String path, Map<String, String> fieldErrors) {
		return new ApiError(
				false,
				OffsetDateTime.now(ZoneOffset.UTC),
				code.status().value(),
				code,
				message,
				path,
				fieldErrors == null || fieldErrors.isEmpty() ? null : Map.copyOf(fieldErrors));
	}

	/** Validation error carrying the request's field → message map. */
	public static ApiError validation(String message, String path, Map<String, String> fieldErrors) {
		return of(ErrorCode.VALIDATION_ERROR, message, path, fieldErrors);
	}
}
