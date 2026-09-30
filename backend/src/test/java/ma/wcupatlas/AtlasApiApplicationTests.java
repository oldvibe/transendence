package ma.wcupatlas;

import ma.wcupatlas.modules.PostgresProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Scaffold smoke test — boots the complete context. Under T7 the datasource is
 * the shared Testcontainers postgres (Flyway off, Hibernate create-drop — V1 is
 * still a placeholder), so {@code ./mvnw test} needs no local atlas-db on 5432.
 */
@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class AtlasApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
