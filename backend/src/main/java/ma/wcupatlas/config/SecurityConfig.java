package ma.wcupatlas.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import ma.wcupatlas.modules.auth.security.CustomUserDetailsService;
import ma.wcupatlas.modules.auth.security.JwtAuthenticationFilter;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ApiError;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless security for the catalog, account API, CORS preflight, API docs,
 * health and Prometheus. Catalog reads are intentionally public; all writes
 * outside the auth entry points remain protected.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	/** Frozen contract: read-only catalog under /api/v1. */
	private static final String[] PUBLIC_GET_CATALOG = {
			"/api/v1/media/**",
			"/api/v1/cities", "/api/v1/cities/**",
			"/api/v1/matches", "/api/v1/matches/**",
			"/api/v1/teams", "/api/v1/teams/**",
			"/api/v1/hotels", "/api/v1/hotels/**",
			"/api/v1/restaurants", "/api/v1/restaurants/**",
			"/api/v1/transport", "/api/v1/transport/**",
			"/api/v1/places", "/api/v1/places/**"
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

	/** STOMP handshake endpoint registered by WebSocketConfig. */
	private static final String[] PUBLIC_WEBSOCKET = {
			"/ws", "/ws/**"
	};

	private final ObjectProvider<CustomUserDetailsService> customUserDetailsServiceProvider;
	private final ObjectProvider<JwtService> jwtServiceProvider;
	private final ObjectProvider<UserRepository> userRepositoryProvider;
	private final MessageSource messageSource;
	private final ObjectMapper objectMapper = new ObjectMapper();

	public SecurityConfig(ObjectProvider<CustomUserDetailsService> customUserDetailsServiceProvider,
			ObjectProvider<JwtService> jwtServiceProvider,
			ObjectProvider<UserRepository> userRepositoryProvider,
			MessageSource messageSource) {
		this.customUserDetailsServiceProvider = customUserDetailsServiceProvider;
		this.jwtServiceProvider = jwtServiceProvider;
		this.userRepositoryProvider = userRepositoryProvider;
		this.messageSource = messageSource;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((request, response, authException) -> {
					boolean invalidToken = Boolean.TRUE.equals(
						request.getAttribute(JwtAuthenticationFilter.INVALID_TOKEN_ATTRIBUTE));
					writeSecurityError(
						request,
						response,
						HttpStatus.UNAUTHORIZED,
						invalidToken ? "INVALID_TOKEN" : "AUTH_REQUIRED",
						invalidToken ? "error.auth.invalidAccessToken" : "error.auth.required");
				})
				.accessDeniedHandler((request, response, accessDeniedException) ->
					writeSecurityError(request, response, HttpStatus.FORBIDDEN, "FORBIDDEN", "error.forbidden")))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_GET_CATALOG).permitAll()
				.requestMatchers(PUBLIC_DOCS).permitAll()
				.requestMatchers(PUBLIC_OPS).permitAll()
				.requestMatchers(PUBLIC_WEBSOCKET).permitAll()
				.requestMatchers("/api/admin/**").hasRole("ADMIN")
				.requestMatchers(HttpMethod.POST,
					"/api/v1/auth/register",
					"/api/v1/auth/login",
					"/api/v1/auth/refresh",
					"/api/v1/auth/logout",
					"/api/v1/auth/google",
					"/api/v1/auth/2fa/verify").permitAll()
				.anyRequest().authenticated());

		customUserDetailsServiceProvider.ifAvailable(customUserDetailsService ->
				http.authenticationProvider(authenticationProvider(customUserDetailsService)));
		jwtServiceProvider.ifAvailable(jwtService ->
				userRepositoryProvider.ifAvailable(userRepository ->
						http.addFilterBefore(new JwtAuthenticationFilter(jwtService, userRepository),
								UsernamePasswordAuthenticationFilter.class)));
		return http.build();
	}

	private void writeSecurityError(
		jakarta.servlet.http.HttpServletRequest request,
		HttpServletResponse response,
		HttpStatus status,
		String code,
		String messageKey
	) throws java.io.IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		String message = messageSource.getMessage(messageKey, null, messageKey, request.getLocale());
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("success", false);
		body.put("timestamp", OffsetDateTime.now().toString());
		body.put("status", status.value());
		body.put("code", code);
		body.put("message", message);
		body.put("path", request.getRequestURI());
		objectMapper.writeValue(response.getOutputStream(), body);
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationProvider authenticationProvider(CustomUserDetailsService customUserDetailsService) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);
		provider.setPasswordEncoder(passwordEncoder());
		return provider;
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

}
