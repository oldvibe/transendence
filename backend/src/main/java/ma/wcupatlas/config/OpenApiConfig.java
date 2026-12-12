package ma.wcupatlas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata for the public catalog and authenticated account API.
 * Swagger UI is served at {@code /swagger-ui.html}; public route rules live in
 * {@link SecurityConfig}.
 */
@Configuration
public class OpenApiConfig {

	public static final String SESSION_SCHEME = "sessionCookie";

	@Bean
	public OpenAPI atlasMatchOpenAPI() {
		SecurityScheme sessionCookie = new SecurityScheme()
				.name("JSESSIONID")
				.type(SecurityScheme.Type.APIKEY)
				.in(SecurityScheme.In.COOKIE)
				.description("HTTP session cookie established by POST /api/v1/auth/login.");

		return new OpenAPI()
				.info(new Info()
						.title("AtlasMatch API")
						.description("World Cup 2030 travel platform. Public catalog endpoints support "
								+ "English, French, and Arabic; protected account endpoints require an HTTP session. "
								+ "Responses use the documented pagination and error shapes.")
						.version("v1")
						.license(new License().name("Proprietary")))
				.servers(List.of(new Server().url("/").description("Current server")))
				.components(new Components().addSecuritySchemes(SESSION_SCHEME, sessionCookie))
				.tags(List.of(
						new Tag().name("Cities").description("Host cities and stadiums"),
						new Tag().name("Matches").description("World Cup 2030 fixtures"),
						new Tag().name("Catalog").description("Hotels, restaurants, transport, and places"),
						new Tag().name("Auth").description("Registration and session-based login"),
						new Tag().name("Users").description("Authenticated user profile")));
	}
}
