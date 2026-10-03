package ma.wcupatlas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI document metadata (T8.1) — served at {@code /v3/api-docs} and
 * rendered by Swagger UI at {@code /swagger-ui.html} (both public GETs, see
 * SecurityConfig). Endpoint-level annotations live on the controllers
 * (docs/api-conventions.md is the contract each operation mirrors).
 */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI atlasOpenApi() {
		return new OpenAPI().info(new Info()
				.title("WCup Atlas API")
				.description("""
						Read-only World Cup catalog: cities, matches, hotels, restaurants, \
						transport and places. Contract: docs/api-conventions.md — frozen \
						PageResponse pagination ({content, page, size, totalElements, totalPages}), \
						standard error shape ({timestamp, status, code, message, path, fieldErrors}), \
						per-endpoint sort whitelists (unknown field → 400). All catalog GETs are public.\
						""")
				.version("v1"));
	}
}
