package ma.wcupatlas.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Stable, machine-readable error codes from docs/api-conventions.md ("Error
 * shape"). The frontend switches on {@link #name()} — never rename or remove a
 * value unless the corresponding API behavior is intentionally retired.
 *
 * <p>The six contract codes are {@code VALIDATION_ERROR}, {@code UNAUTHORIZED},
 * {@code FORBIDDEN}, {@code NOT_FOUND}, {@code CONFLICT}, and
 * {@code INTERNAL_ERROR}. The two protocol-level codes at the end cover
 * framework errors (wrong HTTP method / unsupported content type) so every
 * response still uses the shared error model.
 */
public enum ErrorCode {

	VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
	MISSING_FIELDS(HttpStatus.BAD_REQUEST),
	INVALID_EMAIL(HttpStatus.BAD_REQUEST),
	PASSWORD_TOO_SHORT(HttpStatus.BAD_REQUEST),
	PASSWORD_TOO_LONG(HttpStatus.BAD_REQUEST),
	TERMS_NOT_ACCEPTED(HttpStatus.BAD_REQUEST),
	INVALID_DATE(HttpStatus.BAD_REQUEST),
	INVALID_RATING(HttpStatus.BAD_REQUEST),
	INVALID_DISTANCE(HttpStatus.BAD_REQUEST),
	INVALID_PRICE_RANGE(HttpStatus.BAD_REQUEST),
	NEGATIVE_PRICE(HttpStatus.BAD_REQUEST),
	SEARCH_TOO_LONG(HttpStatus.BAD_REQUEST),
	MESSAGE_TOO_LONG(HttpStatus.BAD_REQUEST),
	INVALID_SORT(HttpStatus.BAD_REQUEST),
	INVALID_LANGUAGE(HttpStatus.BAD_REQUEST),
	JOIN_CONVERSATION_REQUIRED(HttpStatus.FORBIDDEN),
	INVALID_TRIP_DATES(HttpStatus.BAD_REQUEST),
	TRIP_TOO_LONG(HttpStatus.BAD_REQUEST),
	TRIP_START_IN_PAST(HttpStatus.BAD_REQUEST),
	TRIP_TITLE_REQUIRED(HttpStatus.BAD_REQUEST),
	TRIP_ITEM_OUTSIDE_DATES(HttpStatus.BAD_REQUEST),
	TRIP_ITEM_LINK_REQUIRED(HttpStatus.BAD_REQUEST),
	NOTE_WITH_LINKED_ITEM(HttpStatus.BAD_REQUEST),
	TRIP_ITEM_FROM_OTHER_CITY(HttpStatus.BAD_REQUEST),
	IMAGE_REQUIRED(HttpStatus.BAD_REQUEST),
	IMAGE_TOO_LARGE(HttpStatus.BAD_REQUEST),
	INVALID_IMAGE(HttpStatus.BAD_REQUEST),
	UNSUPPORTED_IMAGE_FORMAT(HttpStatus.BAD_REQUEST),
	IMAGE_DIMENSIONS_TOO_LARGE(HttpStatus.BAD_REQUEST),
	INVALID_HOTEL_TYPE(HttpStatus.BAD_REQUEST),
	INVALID_RESTAURANT_PRICE_RANGE(HttpStatus.BAD_REQUEST),
	INVALID_CUISINE(HttpStatus.BAD_REQUEST),
	INVALID_TRANSPORT_MODE(HttpStatus.BAD_REQUEST),
	INVALID_PLACE_TYPE(HttpStatus.BAD_REQUEST),
	INVALID_PAGE(HttpStatus.BAD_REQUEST),
	INVALID_SORT_FIELD(HttpStatus.BAD_REQUEST),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
	TOO_MANY_LOGIN_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS),
	WRONG_PASSWORD(HttpStatus.UNAUTHORIZED),
	AUTH_REQUIRED(HttpStatus.UNAUTHORIZED),
	EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT),
	ADMIN_SELF_LOCKOUT(HttpStatus.CONFLICT),
	LAST_ADMIN_REQUIRED(HttpStatus.CONFLICT),
	ACCOUNT_DISABLED(HttpStatus.UNAUTHORIZED),
	INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED),
	TWO_FACTOR_ALREADY_ENABLED(HttpStatus.BAD_REQUEST),
	TWO_FACTOR_NOT_ENABLED(HttpStatus.BAD_REQUEST),
	TWO_FACTOR_LOCKED(HttpStatus.BAD_REQUEST),
	INVALID_TWO_FACTOR_CODE(HttpStatus.BAD_REQUEST),
	FORBIDDEN(HttpStatus.FORBIDDEN),
	NOT_FOUND(HttpStatus.NOT_FOUND),
	CONFLICT(HttpStatus.CONFLICT),
	SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
	PAYLOAD_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE),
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
