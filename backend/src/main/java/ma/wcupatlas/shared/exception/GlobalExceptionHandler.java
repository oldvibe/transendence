package ma.wcupatlas.shared.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Canonical shared-kernel handler — the ONLY producer of error bodies
 * (docs/api-conventions.md "Error shape"; owner per docs/team/01-backend-lead.md):
 *
 * <pre>{ "timestamp", "status", "code", "message", "path", "fieldErrors" }</pre>
 *
 * <p>{@code code} is the stable machine-readable string the frontend switches
 * on: VALIDATION_ERROR, NOT_FOUND, INTERNAL_ERROR (UNAUTHORIZED/FORBIDDEN/
 * CONFLICT arrive with M2's auth wiring). {@code fieldErrors} is present only
 * for VALIDATION_ERROR.
 *
 * <p>Swap history: M3's stub served this shape minus {@code code}/{@code fieldErrors};
 * its <b>type-mismatch → 400</b> case (unparseable UUID/number/date params in the
 * standard shape) is contract behaviour and survived the swap intact — do not regress it.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private final MessageSource messageSource;
	private final ApiLanguageResolver apiLanguageResolver;

	public GlobalExceptionHandler(MessageSource messageSource, ApiLanguageResolver apiLanguageResolver) {
		this.messageSource = messageSource;
		this.apiLanguageResolver = apiLanguageResolver;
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
		String message = ex.getResource() == null
				? ex.getMessage()
				: localized("error.not-found", request, ex.getResource(), ex.getResourceId());
		return build(HttpStatus.NOT_FOUND, "NOT_FOUND", message, request, null);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiError> handleConflict(ConflictException ex, HttpServletRequest request) {
		return build(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), request, null);
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage(), request, null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
		return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage(), request, null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage(), request, null);
	}

	/**
	 * Query-object validation + unknown sort/enum values → 400. Message strings
	 * are stable and test-asserted (docs/api-handoff-m5.md §2 400 table).
	 */
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage(), request, null);
	}

	/**
	 * Unparseable UUID/number/date params → 400 in the standard shape, never
	 * Spring's default 400-without-shape and never a 500. Kept from the M3 stub
	 * (carry-over requirement for this swap).
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
				localized("error.invalid-value", request, ex.getName()), request, null);
	}

	/** Bean validation → 400 with {@code fieldErrors} keyed by request field name. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(fe -> fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
		String message = fieldErrors.entrySet().stream()
				.findFirst()
				.map(e -> e.getKey() + ": " + e.getValue())
				.orElse("Validation failed");
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, request, fieldErrors);
	}

	/** Unknown URL inside the app → 404 (the catch-all below must not turn this into a 500). */
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "NOT_FOUND",
				localized("error.no-route", request, request.getRequestURI()), request, null);
	}

	/** Anything uncaught → 500 INTERNAL_ERROR; details go to the log, never to the client. */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
				localized("error.internal", request), request, null);
	}

	private String localized(String code, HttpServletRequest request, Object... arguments) {
		return messageSource.getMessage(code, arguments, fallbackMessage(code, arguments),
				java.util.Locale.forLanguageTag(apiLanguageResolver.resolveForMessage(request)));
	}

	/** Keeps the canonical English error contract available in narrow MVC slices. */
	private static String fallbackMessage(String code, Object... arguments) {
		return switch (code) {
			case "error.not-found" -> arguments[0] + " not found: " + arguments[1];
			case "error.invalid-value" -> arguments[0] + ": invalid value";
			case "error.no-route" -> "No route for " + arguments[0];
			case "error.internal" -> "Internal error";
			default -> code;
		};
	}

	private ResponseEntity<ApiError> build(HttpStatus status, String code, String message,
			HttpServletRequest request, Map<String, String> fieldErrors) {
		return ResponseEntity.status(status).body(new ApiError(
				OffsetDateTime.now(),
				status.value(),
				code,
				message,
				request.getRequestURI(),
				fieldErrors));
	}
}
