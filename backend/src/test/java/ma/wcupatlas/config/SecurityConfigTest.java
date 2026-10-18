package ma.wcupatlas.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Security wiring — docs/api-conventions.md "Authentication": public catalog
 * GETs, auth POSTs, Swagger and ops endpoints need no token; protected routes
 * answer 401 and non-admin admin calls 403, both in the shared error shape.
 */
@WebMvcTest(controllers = SecurityConfigTest.SecuredEndpoints.class)
@Import({SecurityConfig.class, CorsConfig.class, SecurityConfigTest.SecuredEndpoints.class})
class SecurityConfigTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void publicCatalogGetNeedsNoToken() throws Exception {
		mockMvc.perform(get("/api/v1/cities")).andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/hotels")).andExpect(status().isOk());
	}

	@Test
	void publicAuthPostNeedsNoToken() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")).andExpect(status().isOk());
	}

	@Test
	void swaggerRouteNeedsNoToken() throws Exception {
		mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isOk());
	}

	@Test
	void protectedRouteWithoutTokenIs401InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.path").value("/api/v1/users/me"));
	}

	@Test
	@WithMockUser(roles = "USER")
	void protectedRouteWithAuthenticatedUserIsAllowed() throws Exception {
		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isOk());
	}

	@Test
	@WithMockUser(roles = "USER")
	void adminRouteWithNonAdminIs403InStandardShape() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ping"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void adminRouteWithAdminIsAllowed() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ping")).andExpect(status().isOk());
	}

	@Test
	void corsPreflightFromConfiguredOriginIsAllowed() throws Exception {
		mockMvc.perform(options("/api/v1/cities")
						.header("Origin", "http://localhost:4200")
						.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
	}

	@RestController
	static class SecuredEndpoints {

		@GetMapping("/api/v1/cities")
		String cities() {
			return "cities";
		}

		@GetMapping("/api/v1/hotels")
		String hotels() {
			return "hotels";
		}

		@PostMapping("/api/v1/auth/login")
		String login() {
			return "login";
		}

		@GetMapping("/swagger-ui.html")
		String swagger() {
			return "swagger";
		}

		@GetMapping("/api/v1/users/me")
		String me() {
			return "me";
		}

		@GetMapping("/api/v1/admin/ping")
		String admin() {
			return "admin";
		}
	}
}
