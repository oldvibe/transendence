package ma.wcupatlas.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import ma.wcupatlas.shared.exception.ApiError;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.json.JsonMapper;

/**
 * Application security wiring — contract: docs/api-conventions.md
 * ("Authentication"). The chain is stateless and defers token validation to the
 * JWT filter owned by M2: the clearly marked hook point below is where that
 * filter is added. Until it lands, protected routes correctly answer 401.
 *
 * <p>Public routes (no token): {@code GET} on the catalog modules, the three
 * auth entry points, Swagger/OpenAPI, health and Prometheus. Everything else
 * requires authentication; {@code /api/v1/admin/**} requires {@code ROLE_ADMIN}.
 * Unauthenticated and forbidden requests use the same {@link ApiError} shape as
 * every other error.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	/** Frozen public GET contract: catalog is readable without a token. */
	private static final String[] PUBLIC_GETS = {
			"/api/v1/cities/**",
			"/api/v1/matches/**",
			"/api/v1/hotels/**",
			"/api/v1/restaurants/**",
			"/api/v1/transport/**",
			"/api/v1/places/**"
	};

	private static final String[] PUBLIC_AUTH_POSTS = {
			"/api/v1/auth/register",
			"/api/v1/auth/login",
			"/api/v1/auth/refresh"
	};

	private static final String[] PUBLIC_DOCS = {
			"/swagger-ui.html",
			"/swagger-ui/**",
			"/v3/api-docs",
			"/v3/api-docs/**",
			"/v3/api-docs.yaml"
	};

	private static final String[] PUBLIC_OPS = {
			"/actuator/health",
			"/actuator/health/**",
			"/actuator/prometheus"
	};

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JsonMapper jsonMapper) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						// CORS preflight happens before authentication.
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers(HttpMethod.GET, PUBLIC_GETS).permitAll()
						.requestMatchers(HttpMethod.POST, PUBLIC_AUTH_POSTS).permitAll()
						.requestMatchers(PUBLIC_DOCS).permitAll()
						.requestMatchers(PUBLIC_OPS).permitAll()
						.requestMatchers("/error").permitAll()
						.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint((request, response, exception) -> writeError(
								response, jsonMapper, ErrorCode.UNAUTHORIZED,
								"Authentication required", request.getRequestURI()))
						.accessDeniedHandler((request, response, exception) -> writeError(
								response, jsonMapper, ErrorCode.FORBIDDEN,
								"Access denied", request.getRequestURI())))
				// M2 hook point — register the JWT filter here when it lands:
				// .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable);
		return http.build();
	}

	private static void writeError(HttpServletResponse response, JsonMapper jsonMapper, ErrorCode code,
			String message, String path) throws IOException {
		response.setStatus(code.status().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		jsonMapper.writeValue(response.getOutputStream(), ApiError.of(code, message, path));
	}
}
