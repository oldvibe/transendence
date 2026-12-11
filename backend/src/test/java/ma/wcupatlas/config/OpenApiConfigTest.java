package ma.wcupatlas.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

/** OpenAPI metadata — title/version and the HTTP session cookie scheme. */
class OpenApiConfigTest {

	@Test
	void exposesApiMetadataAndSessionCookieScheme() {
		OpenAPI openApi = new OpenApiConfig().atlasMatchOpenAPI();

		assertThat(openApi.getInfo().getTitle()).isEqualTo("AtlasMatch API");
		assertThat(openApi.getInfo().getVersion()).isEqualTo("v1");

		var scheme = openApi.getComponents()
				.getSecuritySchemes()
				.get(OpenApiConfig.SESSION_SCHEME);
		assertThat(scheme).isNotNull();
		assertThat(scheme.getType().toString()).isEqualTo("apiKey");
		assertThat(scheme.getIn().toString()).isEqualTo("cookie");
		assertThat(scheme.getName()).isEqualTo("JSESSIONID");
	}
}
