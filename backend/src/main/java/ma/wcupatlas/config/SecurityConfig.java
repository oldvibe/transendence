package ma.wcupatlas.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import ma.wcupatlas.modules.auth.security.CustomUserDetailsService;
import ma.wcupatlas.modules.auth.security.EnabledAccountSessionFilter;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.servlet.CookieSameSiteSupplier;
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
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Session security for the catalog, account API, CORS preflight, API docs and
 * health. Catalog reads are intentionally public; all writes outside the auth
 * entry points remain protected.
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
			"/actuator/health/**"
	};

	/** STOMP handshake endpoint registered by WebSocketConfig. */
	private static final String[] PUBLIC_WEBSOCKET = {
			"/ws", "/ws/**"
	};

	private final ObjectProvider<CustomUserDetailsService> customUserDetailsServiceProvider;
	private final MessageSource messageSource;
	private final boolean sessionCookieSecure;
	private final String cookieSameSite;
	private final ObjectMapper objectMapper = new ObjectMapper();

	public SecurityConfig(ObjectProvider<CustomUserDetailsService> customUserDetailsServiceProvider,
			MessageSource messageSource,
			@Value("${server.servlet.session.cookie.secure:false}") boolean sessionCookieSecure,
			@Value("${server.servlet.session.cookie.same-site:lax}") String cookieSameSite) {
		this.customUserDetailsServiceProvider = customUserDetailsServiceProvider;
		this.messageSource = messageSource;
		this.sessionCookieSecure = sessionCookieSecure;
		this.cookieSameSite = cookieSameSite;
	}

	@Bean
	CookieCsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		csrfTokenRepository.setHeaderName("X-XSRF-TOKEN");
		csrfTokenRepository.setCookieCustomizer(cookie -> cookie
				.path("/")
				.sameSite(cookieSameSite)
				.secure(sessionCookieSecure));
		return csrfTokenRepository;
	}

	@Bean
	CookieSameSiteSupplier sessionCookieSameSiteSupplier() {
		CookieSameSiteSupplier supplier = switch (cookieSameSite.toLowerCase(Locale.ROOT)) {
			case "lax" -> CookieSameSiteSupplier.ofLax();
			case "strict" -> CookieSameSiteSupplier.ofStrict();
			case "none" -> CookieSameSiteSupplier.ofNone();
			default -> throw new IllegalArgumentException("Session cookie SameSite must be lax, strict, or none");
		};
		return supplier.whenHasName("JSESSIONID");
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			CookieCsrfTokenRepository csrfTokenRepository,
			UserRepository userRepository)
			throws Exception {
		http
			.cors(Customizer.withDefaults())
			.csrf(csrf -> csrf
				.csrfTokenRepository(csrfTokenRepository)
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
				.addObjectPostProcessor(new ObjectPostProcessor<CsrfFilter>() {
					@Override
					public <O extends CsrfFilter> O postProcess(O filter) {
						filter.setAccessDeniedHandler((request, response, exception) ->
							writeSecurityError(request, response, HttpStatus.FORBIDDEN,
								"FORBIDDEN", "error.forbidden"));
						return filter;
					}
				}))
			.sessionManagement(session -> session
				.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
				.sessionFixation(fixation -> fixation.changeSessionId())
				.invalidSessionStrategy((request, response) ->
					writeSecurityError(request, response, HttpStatus.UNAUTHORIZED,
						"AUTH_REQUIRED", "error.auth.required")))
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((request, response, authException) -> {
					writeSecurityError(
						request,
						response,
						HttpStatus.UNAUTHORIZED,
						"AUTH_REQUIRED",
						"error.auth.required");
				})
				.accessDeniedHandler((request, response, accessDeniedException) ->
					writeSecurityError(request, response, HttpStatus.FORBIDDEN, "FORBIDDEN", "error.forbidden")))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_GET_CATALOG).permitAll()
				.requestMatchers(PUBLIC_DOCS).permitAll()
				.requestMatchers(PUBLIC_OPS).permitAll()
				.requestMatchers(PUBLIC_WEBSOCKET).permitAll()
				.requestMatchers("/api/admin/**", "/api/v1/admin/**").hasRole("ADMIN")
				.requestMatchers(HttpMethod.POST,
					"/api/v1/auth/register",
					"/api/v1/auth/login",
					"/api/v1/auth/logout",
					"/api/v1/auth/google",
					"/api/v1/auth/2fa/verify").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf").permitAll()
				.anyRequest().authenticated());

		http.addFilterAfter(new EnabledAccountSessionFilter(userRepository),
				org.springframework.security.web.context.SecurityContextHolderFilter.class);
		customUserDetailsServiceProvider.ifAvailable(customUserDetailsService ->
				http.authenticationProvider(authenticationProvider(customUserDetailsService)));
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
