package ma.wcupatlas.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import ma.wcupatlas.modules.auth.security.CustomUserDetailsService;
import ma.wcupatlas.modules.auth.security.JwtAuthenticationFilter;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ApiError;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Stateless security for the catalog, account API, CORS preflight, API docs,
 * health and Prometheus. Catalog reads are intentionally public; all writes
 * outside the auth entry points remain protected.
 */
@Configuration
@EnableWebSecurity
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

	public SecurityConfig(ObjectProvider<CustomUserDetailsService> customUserDetailsServiceProvider,
			ObjectProvider<JwtService> jwtServiceProvider,
			ObjectProvider<UserRepository> userRepositoryProvider) {
		this.customUserDetailsServiceProvider = customUserDetailsServiceProvider;
		this.jwtServiceProvider = jwtServiceProvider;
		this.userRepositoryProvider = userRepositoryProvider;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JsonMapper jsonMapper) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers(HttpMethod.GET, PUBLIC_GET_CATALOG).permitAll()
						.requestMatchers("/api/v1/auth/**").permitAll()
						.requestMatchers(PUBLIC_DOCS).permitAll()
						.requestMatchers(PUBLIC_OPS).permitAll()
						.requestMatchers(PUBLIC_WEBSOCKET).permitAll()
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
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable);

		customUserDetailsServiceProvider.ifAvailable(customUserDetailsService ->
				http.authenticationProvider(authenticationProvider(customUserDetailsService)));
		jwtServiceProvider.ifAvailable(jwtService ->
				userRepositoryProvider.ifAvailable(userRepository ->
						http.addFilterBefore(new JwtAuthenticationFilter(jwtService, userRepository),
								UsernamePasswordAuthenticationFilter.class)));
		return http.build();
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

	private static void writeError(HttpServletResponse response, JsonMapper jsonMapper, ErrorCode code,
			String message, String path) throws IOException {
		response.setStatus(code.status().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		jsonMapper.writeValue(response.getOutputStream(), ApiError.of(code, message, path));
	}
}
