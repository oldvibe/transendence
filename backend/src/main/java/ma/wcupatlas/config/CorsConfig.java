package ma.wcupatlas.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS wiring for direct browser calls (dev normally proxies through Angular,
 * so this mainly matters for prod origins). The allow-list comes from
 * {@code app.cors.origin} ({@code APP_CORS_ORIGIN}), comma-separated for
 * multiple explicit origins. Wildcard origins are not permitted with session
 * cookies.
 */
@Configuration
public class CorsConfig {

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.origin:http://localhost:4200}") String allowedOrigins) {
		List<String> origins = Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(origin -> !origin.isEmpty())
				.toList();
		if (origins.isEmpty() || origins.contains("*") || origins.stream().anyMatch(origin -> origin.contains("*"))) {
			throw new IllegalArgumentException("app.cors.origin must contain explicit origins and no wildcards");
		}
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(origins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of(
				"Content-Type", "Accept", "Origin", "X-Requested-With", "X-XSRF-TOKEN"));
		configuration.setExposedHeaders(List.of("Location", "Content-Language"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}
}
