package ma.wcupatlas.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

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
	/** PostgreSQL SQLSTATE for a duplicate value in a unique index. */
	private static final String UNIQUE_VIOLATION = "23505";

	/** PostgreSQL SQLSTATE for text it cannot store, such as a NUL character. */
	private static final String INVALID_TEXT = "22021";

	private final MessageSource messageSource;
	private final ApiLanguageResolver apiLanguageResolver;

	public GlobalExceptionHandler(MessageSource messageSource, ApiLanguageResolver apiLanguageResolver) {
		this.messageSource = messageSource;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		String message = ex.getResource() == null
				? ex.resolveMessage(messageSource, java.util.Locale.forLanguageTag(apiLanguageResolver.resolveForMessage(request)))
				: localized("error.notFound.resource", request);
		return build(ErrorCode.NOT_FOUND, message, request, null);
	}

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest request) {
		return build(ex.getCode(), ex.resolveMessage(messageSource, java.util.Locale.forLanguageTag(apiLanguageResolver.resolveForMessage(request))), request, null);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiError> handleConflict(ConflictException ex, HttpServletRequest request) {
		return build(ex.getCode(), ex.resolveMessage(messageSource, java.util.Locale.forLanguageTag(apiLanguageResolver.resolveForMessage(request))), request, null);
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
		return build(ex.getCode(), ex.resolveMessage(messageSource,
			java.util.Locale.forLanguageTag(apiLanguageResolver.resolveForMessage(request))), request, null);
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
		return build(ex.getCode(), ex.getMessage(), request, null);
	}

	/** {@code @Valid} request bodies inside controllers. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(FieldError::getDefaultMessage)
				.filter(value -> value != null && !value.isBlank())
				.findFirst()
				.orElse("Please check the highlighted fields.");
		return validationError(validationCode(ex.getBindingResult()), message, ex.getBindingResult(), request);
	}

	/** Form/query-object binding failures that are not {@code MethodArgumentNotValidException}. */
	@ExceptionHandler(BindException.class)
	public ResponseEntity<ApiError> handleBinding(BindException ex, HttpServletRequest request) {
		return validationError(validationCode(ex.getBindingResult()), "Please check the highlighted fields.",
				ex.getBindingResult(), request);
	}

	/** Validation of controller method parameters ({@code @Min}, {@code @Pattern}, …). */
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ApiError> handleMethodValidation(HandlerMethodValidationException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(result -> {
			String parameter = result.getMethodParameter().getParameterName();
			String key = parameter == null ? "request" : parameter;
			result.getResolvableErrors().forEach(error -> putIfAbsent(fieldErrors, key, messageOf(error)));
		});
		ex.getCrossParameterValidationResults()
				.forEach(error -> putIfAbsent(fieldErrors, "request", messageOf(error)));
		return build(ErrorCode.VALIDATION_ERROR, "Please check the highlighted fields.", request, fieldErrors);
	}

	/** Bean validation outside MVC binding (e.g. service-level {@code @Validated}). */
	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getConstraintViolations().forEach(violation -> putIfAbsent(
				fieldErrors, violation.getPropertyPath().toString(), violation.getMessage()));
		return build(ErrorCode.VALIDATION_ERROR, "Please check the highlighted fields.", request, fieldErrors);
	}

	/**
	 * Query params with unparseable values (UUID/number/date) must be 400 in the
	 * standard shape, never Spring's default body or a 500.
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		fieldErrors.put(ex.getName(), "Please enter a valid value.");
		return build(ErrorCode.VALIDATION_ERROR,
				localized("error.invalid-value", request, ex.getName()), request, fieldErrors);
	}

	/** A blank path id (e.g. {@code /cities/%20}) is an invalid value, not a server error. */
	@ExceptionHandler(MissingPathVariableException.class)
	public ResponseEntity<ApiError> handleMissingPathVariable(MissingPathVariableException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		fieldErrors.put(ex.getVariableName(), "Please enter a valid value.");
		return build(ErrorCode.VALIDATION_ERROR,
				localized("error.invalid-value", request, ex.getVariableName()), request, fieldErrors);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		fieldErrors.put(ex.getParameterName(), "This field is required.");
		return build(ErrorCode.MISSING_FIELDS, "Please complete the missing required fields.", request, fieldErrors);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadableMessage(HttpMessageNotReadableException ex,
			HttpServletRequest request) {
		return build(ErrorCode.VALIDATION_ERROR, "Please send a valid request and try again.", request, null);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		return build(ErrorCode.NOT_FOUND,
				localized("error.no-route", request, request.getRequestURI()), request, null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
		return build(ErrorCode.AUTH_REQUIRED,
				ex.getMessage() == null || ex.getMessage().isBlank()
						? "Please sign in to continue."
						: ex.getMessage(),
				request, null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return build(ErrorCode.FORBIDDEN, "You don't have permission to do this.", request, null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		return build(ErrorCode.METHOD_NOT_ALLOWED, "This action is not available. Please use a supported option.", request, null);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE,
				"Please choose a supported file type.", request, null);
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ResponseEntity<ApiError> handleNotAcceptable(HttpMediaTypeNotAcceptableException ex,
			HttpServletRequest request) {
		return build(HttpStatus.NOT_ACCEPTABLE, ErrorCode.VALIDATION_ERROR,
				"Please send a valid request and try again.", request, null);
	}

	/** Two simultaneous requests can both pass an "already exists" check; the unique index stops the second. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
		if (ex.getMostSpecificCause() instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
			return build(ErrorCode.CONFLICT, localized("error.conflict.duplicate", request), request, null);
		}
		if (ex.getMostSpecificCause() instanceof SQLException sql && INVALID_TEXT.equals(sql.getSQLState())) {
			return build(ErrorCode.VALIDATION_ERROR, "Please enter a valid value.", request, null);
		}
		return handleUnexpected(ex, request);
	}

	/** Last resort: never leak exception details or stack traces to clients. */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiError> handleUploadTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request) {
		return build(ErrorCode.PAYLOAD_TOO_LARGE, "The image is too large. Please choose one smaller than 5 MB.", request, null);
	}

	/** An upload body that cannot be read, for example without its multipart boundary. */
	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<ApiError> handleUnreadableUpload(MultipartException ex, HttpServletRequest request) {
		return build(ErrorCode.VALIDATION_ERROR, "Please send a valid request and try again.", request, null);
	}

	@ExceptionHandler(MissingServletRequestPartException.class)
	public ResponseEntity<ApiError> handleMissingPart(MissingServletRequestPartException ex, HttpServletRequest request) {
		return build(ErrorCode.MISSING_FIELDS, "Please choose a file to upload.", request, null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(ErrorCode.SERVER_ERROR, localized("error.internal", request), request, null);
	}

	private String localized(String code, HttpServletRequest request, Object... arguments) {
		return messageSource.getMessage(code, arguments, fallbackMessage(code, arguments),
				java.util.Locale.forLanguageTag(apiLanguageResolver.resolveForMessage(request)));
	}

	/** Keeps the canonical English error contract available in narrow MVC slices. */
	private static String fallbackMessage(String code, Object... arguments) {
		return switch (code) {
			case "error.not-found" -> arguments[0] + " not found: " + arguments[1];
			case "error.invalid-value" -> "Please enter a valid value.";
			case "error.no-route" -> "We couldn't find what you're looking for.";
			case "error.internal" -> "Something went wrong on our side. Please try again.";
			default -> code;
		};
	}

	private ResponseEntity<ApiError> validationError(ErrorCode code, String message, BindingResult bindingResult,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError fieldError : bindingResult.getFieldErrors()) {
			putIfAbsent(fieldErrors, fieldError.getField(), fieldError.getDefaultMessage());
		}
		bindingResult.getGlobalErrors()
				.forEach(error -> putIfAbsent(fieldErrors, "request", messageOf(error)));
		return build(code, message, request, fieldErrors);
	}

	private static ErrorCode validationCode(BindingResult bindingResult) {
		for (FieldError error : bindingResult.getFieldErrors()) {
			String field = error.getField();
			String lowerMessage = error.getDefaultMessage() == null
					? ""
					: error.getDefaultMessage().toLowerCase(java.util.Locale.ROOT);
			if ("email".equals(field)) {
				if ("NotBlank".equals(error.getCode()) || lowerMessage.contains("required")) {
					return ErrorCode.MISSING_FIELDS;
				}
				return ErrorCode.INVALID_EMAIL;
			}
			if ("password".equals(field) && "Size".equals(error.getCode())) {
				return ErrorCode.PASSWORD_TOO_SHORT;
			}
			if ("termsAccepted".equals(field)) {
				return ErrorCode.TERMS_NOT_ACCEPTED;
			}
			if ("NotBlank".equals(error.getCode()) || "NotNull".equals(error.getCode())) {
				return ErrorCode.MISSING_FIELDS;
			}
		}
		return ErrorCode.VALIDATION_ERROR;
	}

	private ResponseEntity<ApiError> build(ErrorCode code, String message, HttpServletRequest request,
			Map<String, String> fieldErrors) {
		return build(code.status(), code, message, request, fieldErrors);
	}

	/** Always JSON: an unusual {@code Accept} header must not make the error itself fail. */
	private static ResponseEntity<ApiError> build(HttpStatus status, ErrorCode code, String message,
			HttpServletRequest request, Map<String, String> fieldErrors) {
		return ResponseEntity.status(status)
				.contentType(MediaType.APPLICATION_JSON)
				.body(ApiError.of(code, message, request.getRequestURI(), fieldErrors));
	}

	private static void putIfAbsent(Map<String, String> target, String key, String value) {
		target.putIfAbsent(key, value == null || value.isBlank() ? "Please enter a valid value." : value);
	}

	private static String messageOf(MessageSourceResolvable error) {
		String message = error.getDefaultMessage();
		return message == null || message.isBlank() ? "Please enter a valid value." : message;
	}
}
