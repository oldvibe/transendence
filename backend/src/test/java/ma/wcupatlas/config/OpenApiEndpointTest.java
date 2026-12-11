package ma.wcupatlas.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ma.wcupatlas.modules.PostgresProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Wiring check: springdoc actually publishes {@code /v3/api-docs} for the real
 * application context, including the session-cookie scheme and a catalog path. Filters
 * are off — security's public-docs rule is covered by {@link SecurityConfigTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class OpenApiEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void apiDocsPublishMetadataSchemeAndCatalogPaths() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("AtlasMatch API"))
				.andExpect(jsonPath("$.info.version").value("v1"))
				.andExpect(jsonPath("$.components.securitySchemes.sessionCookie.in").value("cookie"))
				.andExpect(jsonPath("$.paths['/api/v1/cities'].get").exists())
				.andExpect(jsonPath("$.paths['/api/v1/hotels'].get").exists());
	}
}
