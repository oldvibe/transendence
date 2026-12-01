package ma.wcupatlas.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Single producer of the standard error shape (docs/api-conventions.md):
 * every module throws domain exceptions and lets this advice map them to
 * {@link ApiError}. Controllers must never hand-roll error responses.
 *
 * <p>Mapping summary:
 * <ul>
 *   <li>{@link ResourceNotFoundException} → 404 {@code NOT_FOUND}</li>
 *   <li>{@link BusinessException} → its {@link ErrorCode} (default
 *       400 {@code VALIDATION_ERROR})</li>
 *   <li>bean/method validation, unparseable or missing parameters → 400
 *       {@code VALIDATION_ERROR} with {@code fieldErrors}</li>
 *   <li>{@link AuthenticationException} → 401 {@code UNAUTHORIZED}</li>
 *   <li>{@link AccessDeniedException} → 403 {@code FORBIDDEN}</li>
 *   <li>anything else → 500 {@code INTERNAL_ERROR} without leaking details</li>
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private final MessageSource messageSource;

	public GlobalExceptionHandler(MessageSource messageSource) {
		this.messageSource = messageSource;
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ApiError(
			OffsetDateTime timestamp,
			int status,
			String code,
			String message,
			String path,
			Map<String, String> fieldErrors) {
	}

	/** Unknown id/resource → 404 with the entity name in the stable message format. */
	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "NOT_FOUND", resolve(ex, request), request, null);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiError> handleConflict(ConflictException ex, HttpServletRequest request) {
		return build(HttpStatus.CONFLICT, "CONFLICT", resolve(ex, request), request, null);
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message("error.auth.invalidCredentials", request), request, null);
	}

	@ExceptionHandler(InvalidTokenException.class)
	public ResponseEntity<ApiError> handleInvalidToken(InvalidTokenException ex, HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", message("error.auth.invalidToken", request), request, null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message("error.auth.invalidCredentials", request), request, null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return build(HttpStatus.FORBIDDEN, "FORBIDDEN", message("error.forbidden", request), request, null);
	}

	/**
	 * Query-object validation + unknown sort/enum values → 400. Message strings
	 * are stable and test-asserted (docs/api-handoff-m5.md §2 400 table).
	 */
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", resolve(ex, request), request, null);
	}

	/**
	 * Query params with unparseable values (UUID/number/date) must be 400 in the
	 * standard shape, never Spring's default body or a 500.
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
				message("error.validation.invalidValue", request, ex.getName()), request, null);
	}

	/** Bean validation → 400 with {@code fieldErrors} keyed by request field name. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(fe -> fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
		String message = fieldErrors.entrySet().stream()
				.findFirst()
				.map(e -> message("error.validation.field", request, e.getKey(), e.getValue()))
				.orElseGet(() -> message("error.validation.failed", request));
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, request, fieldErrors);
	}

	/** Unknown URL inside the app → 404 (the catch-all below must not turn this into a 500). */
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "NOT_FOUND",
				message("error.notFound.route", request, request.getRequestURI()), request, null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
		return build(ErrorCode.UNAUTHORIZED, "Authentication required", request, null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return build(ErrorCode.FORBIDDEN, "Access denied", request, null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		return build(ErrorCode.METHOD_NOT_ALLOWED, "HTTP method not supported: " + ex.getMethod(), request, null);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE,
				"Unsupported media type: " + ex.getContentType(), request, null);
	}

	/** Last resort: never leak exception details or stack traces to clients. */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", message("error.internal", request), request, null);
	}

	private String resolve(LocalizedApiException ex, HttpServletRequest request) {
		return ex.resolveMessage(messageSource, request.getLocale());
	}

	private String message(String key, HttpServletRequest request, Object... arguments) {
		Locale locale = request.getLocale();
		return messageSource.getMessage(key, arguments, key, locale);
	}

	private ResponseEntity<ApiError> validationError(String message, BindingResult bindingResult,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError fieldError : bindingResult.getFieldErrors()) {
			putIfAbsent(fieldErrors, fieldError.getField(), fieldError.getDefaultMessage());
		}
		bindingResult.getGlobalErrors()
				.forEach(error -> putIfAbsent(fieldErrors, "request", messageOf(error)));
		return build(ErrorCode.VALIDATION_ERROR, message, request, fieldErrors);
	}

	private ResponseEntity<ApiError> build(ErrorCode code, String message, HttpServletRequest request,
			Map<String, String> fieldErrors) {
		return ResponseEntity.status(code.status())
				.body(ApiError.of(code, message, request.getRequestURI(), fieldErrors));
	}

	private static void putIfAbsent(Map<String, String> target, String key, String value) {
		target.putIfAbsent(key, value == null || value.isBlank() ? "invalid value" : value);
	}

	private static String messageOf(MessageSourceResolvable error) {
		String message = error.getDefaultMessage();
		return message == null || message.isBlank() ? "invalid value" : message;
	}
}
