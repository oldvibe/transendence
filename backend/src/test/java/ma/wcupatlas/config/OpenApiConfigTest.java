package ma.wcupatlas.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

/** OpenAPI metadata — title/version and the bearer JWT scheme controllers reference. */
class OpenApiConfigTest {

	@Test
	void exposesApiMetadataAndBearerScheme() {
		OpenAPI openApi = new OpenApiConfig().atlasMatchOpenAPI();

		assertThat(openApi.getInfo().getTitle()).isEqualTo("AtlasMatch API");
		assertThat(openApi.getInfo().getVersion()).isEqualTo("v1");

		SecurityScheme scheme = openApi.getComponents()
				.getSecuritySchemes()
				.get(OpenApiConfig.BEARER_SCHEME);
		assertThat(scheme).isNotNull();
		assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
		assertThat(scheme.getScheme()).isEqualTo("bearer");
		assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
	}
}
