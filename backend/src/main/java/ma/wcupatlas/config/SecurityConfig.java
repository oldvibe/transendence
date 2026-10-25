package ma.wcupatlas.config;

import jakarta.servlet.http.HttpServletResponse;
import ma.wcupatlas.modules.auth.security.CustomUserDetailsService;
import ma.wcupatlas.modules.auth.security.JwtAuthenticationFilter;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Public reads, authenticated everything else (docs/api-conventions.md
 * "Authentication": catalog GETs are public, no token).
 *
 * <p>Whitelist scope — deliberately method-aware:
 * <ul>
 *   <li><b>Catalog reads</b>: GET on the six M3 module paths (+ subpaths for
 *       detail/nested routes). POST/PUT/DELETE stay authenticated so write
 *       endpoints (trips, reviews, …) never leak in through a path typo.</li>
 *   <li><b>Swagger</b>: {@code /swagger-ui.html}, {@code /swagger-ui/**},
 *       {@code /v3/api-docs/**} — open like the catalog reads (no auth module
 *       exists yet; revisit when M2's JWT filter lands).</li>
 *   <li><b>/actuator/health</b>: Docker healthcheck + {@code make verify}.</li>
 * </ul>
 *
 * <p>JWT filter hook point for M2: add the filter before
 * {@code UsernamePasswordAuthenticationFilter} here — the chain stays owned by
 * this config (docs/team/01-backend-lead.md).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	/** Frozen contract: read-only catalog under /api/v1 (docs/team/03-backend-catalog.md). */
	private static final String[] PUBLIC_GET_CATALOG = {
			"/api/v1/cities", "/api/v1/cities/**",
			"/api/v1/matches", "/api/v1/matches/**",
			"/api/v1/hotels", "/api/v1/hotels/**",
			"/api/v1/restaurants", "/api/v1/restaurants/**",
			"/api/v1/transport", "/api/v1/transport/**",
			"/api/v1/places", "/api/v1/places/**"
	};

	/** OpenAPI JSON/YAML + Swagger UI (springdoc 3.x defaults). */
	private static final String[] SWAGGER_PATHS = {
			"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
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
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((request, response, authException) ->
					response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
				.accessDeniedHandler((request, response, accessDeniedException) ->
					response.sendError(HttpServletResponse.SC_FORBIDDEN)))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers(HttpMethod.GET, PUBLIC_GET_CATALOG).permitAll()
				.requestMatchers(SWAGGER_PATHS).permitAll()
				.requestMatchers("/actuator/health").permitAll()
				.requestMatchers("/api/v1/auth/**").permitAll()
				.anyRequest().authenticated());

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
}
