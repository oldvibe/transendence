package ma.wcupatlas.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MultipartException;

/**
 * Shared error contract — every exception family maps to the standard
 * {@code { timestamp, status, code, message, path, fieldErrors }} shape from
 * docs/api-conventions.md. Standalone MVC keeps this a fast unit slice.
 */
class GlobalExceptionHandlerTest {

	private MockMvc mockMvc;
	private GlobalExceptionHandler handler;

	@BeforeEach
	void setUp() {
		ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
		messageSource.setBasename("i18n/messages");
		messageSource.setDefaultEncoding("UTF-8");
		handler = new GlobalExceptionHandler(messageSource, new ApiLanguageResolver());
		mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
				.setControllerAdvice(handler)
				.build();
	}

	@Test
	void beanValidationIs400WithFieldErrors() throws Exception {
		mockMvc.perform(post("/test/validate")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("MISSING_FIELDS"))
				.andExpect(jsonPath("$.message").value("Name is required."))
				.andExpect(jsonPath("$.path").value("/test/validate"))
				.andExpect(jsonPath("$.fieldErrors.name").value("Name is required."))
				.andExpect(jsonPath("$.timestamp").isNotEmpty());
	}

	/** Without a fixed content type, writing the error fails too and the caller gets a misleading 401. */
	@Test
	void unsupportedAcceptHeaderIs406WithAJsonError() throws Exception {
		mockMvc.perform(get("/test/body").accept("application/x-unknown"))
				.andExpect(status().isNotAcceptable())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void errorsAreJsonWhateverTheAcceptHeader() throws Exception {
		mockMvc.perform(get("/test/not-found").accept("application/x-unknown"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void unreadableMultipartBodyIs400() throws Exception {
		mockMvc.perform(get("/test/multipart"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void duplicateRowIs409() {
		ResponseEntity<ApiError> response = handler.handleDataIntegrity(
				new DataIntegrityViolationException("insert", new SQLException("duplicate key", "23505")),
				new MockHttpServletRequest("POST", "/test/duplicate"));

		assertThat(response.getStatusCode().value()).isEqualTo(409);
		assertThat(response.getBody().code()).isEqualTo(ErrorCode.CONFLICT);
	}

	/** A missing parent row or value is a bug on our side, not a conflict the user can resolve. */
	@Test
	void otherIntegrityViolationsStay500() {
		ResponseEntity<ApiError> response = handler.handleDataIntegrity(
				new DataIntegrityViolationException("insert", new SQLException("foreign key", "23503")),
				new MockHttpServletRequest("POST", "/test/foreign-key"));

		assertThat(response.getStatusCode().value()).isEqualTo(500);
	}

	@Test
	void methodValidationIs400WithFieldErrors() {
		MethodParameter methodParameter = mock(MethodParameter.class);
		when(methodParameter.getParameterName()).thenReturn("size");
		MessageSourceResolvable error = mock(MessageSourceResolvable.class);
		when(error.getDefaultMessage()).thenReturn("must be greater than or equal to 1");
		ParameterValidationResult parameter = mock(ParameterValidationResult.class);
		when(parameter.getMethodParameter()).thenReturn(methodParameter);
		when(parameter.getResolvableErrors()).thenReturn(List.of(error));
		MethodValidationResult result = mock(MethodValidationResult.class);
		when(result.getParameterValidationResults()).thenReturn(List.of(parameter));
		when(result.getCrossParameterValidationResults()).thenReturn(List.of());

		ResponseEntity<ApiError> response = handler.handleMethodValidation(
				new HandlerMethodValidationException(result),
				new MockHttpServletRequest("GET", "/test/param-validation"));

		assertThat(response.getStatusCode().value()).isEqualTo(400);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().code()).isEqualTo(ErrorCode.VALIDATION_ERROR);
		assertThat(response.getBody().fieldErrors())
				.containsEntry("size", "must be greater than or equal to 1");
	}

	@Test
	void notFoundIs404WithoutFieldErrors() throws Exception {
		mockMvc.perform(get("/test/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.fieldErrors").doesNotExist());
	}

	@Test
	void businessExceptionDefaultsToValidationError() throws Exception {
		mockMvc.perform(get("/test/business"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value("Star rating must be between 1 and 5."));
	}

	@Test
	void businessExceptionCanCarryConflict() throws Exception {
		mockMvc.perform(get("/test/conflict"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.code").value("CONFLICT"))
				.andExpect(jsonPath("$.message").value("An account with this email already exists. Try signing in."));
	}

	@Test
	void unparseableQueryParamIs400WithFieldError() throws Exception {
		mockMvc.perform(get("/test/typed").param("page", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value("Please enter a valid value."))
				.andExpect(jsonPath("$.fieldErrors.page").value("Please enter a valid value."));
	}

	@Test
	void missingQueryParamIs400WithFieldError() throws Exception {
		mockMvc.perform(get("/test/typed"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("MISSING_FIELDS"))
				.andExpect(jsonPath("$.message").value("Please complete the missing required fields."))
				.andExpect(jsonPath("$.fieldErrors.page").value("This field is required."));
	}

	@Test
	void malformedJsonIs400() throws Exception {
		mockMvc.perform(post("/test/read")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value("Please send a valid request and try again."));
	}

	@Test
	void unexpectedExceptionIs500WithoutLeakingDetails() throws Exception {
		mockMvc.perform(get("/test/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.code").value("SERVER_ERROR"))
				.andExpect(jsonPath("$.message").value("Something went wrong on our side. Please try again."));
	}

	@Test
	void everyErrorCodeUsesItsStableUpperSnakeCaseNameAndStatus() throws Exception {
		for (ErrorCode code : ErrorCode.values()) {
			mockMvc.perform(get("/test/code/" + code.name()))
					.andExpect(status().is(code.status().value()))
					.andExpect(jsonPath("$.success").value(false))
					.andExpect(jsonPath("$.status").value(code.status().value()))
					.andExpect(jsonPath("$.code").value(code.name()));
		}
	}

	record SampleRequest(@NotBlank(message = "Name is required.") String name) {
	}

	@RestController
	static class TestController {

		@PostMapping("/test/validate")
		void validate(@Valid @RequestBody SampleRequest request) {
		}

		@PostMapping("/test/read")
		void read(@RequestBody SampleRequest request) {
		}

		@GetMapping("/test/typed")
		void typed(@RequestParam int page) {
		}

		@GetMapping("/test/body")
		SampleRequest body() {
			return new SampleRequest("name");
		}

		@GetMapping("/test/multipart")
		void multipart() {
			throw new MultipartException("no multipart boundary was found");
		}

		@GetMapping("/test/not-found")
		void notFound() {
			throw new ResourceNotFoundException("City", UUID.fromString("00000000-0000-4000-8000-101000100000"));
		}

		@GetMapping("/test/business")
		void business() {
			throw new BusinessException("Star rating must be between 1 and 5.");
		}

		@GetMapping("/test/conflict")
		void conflict() {
			throw new BusinessException(ErrorCode.CONFLICT, "An account with this email already exists. Try signing in.");
		}

		@GetMapping("/test/boom")
		void boom() {
			throw new IllegalStateException("secret internal detail");
		}

		@GetMapping("/test/code/{code}")
		void codedError(@org.springframework.web.bind.annotation.PathVariable String code) {
			throw new BusinessException(ErrorCode.valueOf(code), "Test error.");
		}
	}
}
