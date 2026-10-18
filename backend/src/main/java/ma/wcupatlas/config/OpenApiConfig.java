package ma.wcupatlas.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger metadata — served at {@code /v3/api-docs} and
 * {@code /swagger-ui.html} (public routes in {@link SecurityConfig}).
 *
 * <p>The {@code bearerAuth} scheme is declared globally so protected
 * controllers can opt in with {@code @SecurityRequirement(name = "bearerAuth")};
 * public catalog GETs intentionally have no requirement.
 */
@Configuration
public class OpenApiConfig {

	/** Security scheme name referenced by {@code @SecurityRequirement}. */
	public static final String BEARER_SCHEME = "bearerAuth";

	@Bean
	public OpenAPI atlasMatchOpenAPI() {
		SecurityScheme bearerAuth = new SecurityScheme()
				.name(BEARER_SCHEME)
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")
				.description("Access token from POST /api/v1/auth/login. "
						+ "Send it as: Authorization: Bearer &lt;accessToken&gt;.");

		return new OpenAPI()
				.info(new Info()
						.title("AtlasMatch API")
						.description("AtlasMatch — World Cup 2030 Travel & Community Platform. "
								+ "Public catalog endpoints (cities, matches, hotels, restaurants, "
								+ "transport, places) need no token; everything else requires a JWT. "
								+ "Every error uses the shared { timestamp, status, code, message, path, "
								+ "fieldErrors } shape.")
						.version("v1")
						.license(new License().name("Proprietary")))
				.servers(List.of(new Server().url("/").description("Current server")))
				.components(new Components().addSecuritySchemes(BEARER_SCHEME, bearerAuth))
				.tags(List.of(
						new Tag().name("Cities").description("Host cities and their stadiums"),
						new Tag().name("Matches").description("World Cup 2030 fixtures"),
						new Tag().name("Catalog").description("Hotels, restaurants, transport and places"),
						new Tag().name("Auth").description("Registration, login and token refresh"),
						new Tag().name("Users").description("Authenticated user profile")));
	}
}
