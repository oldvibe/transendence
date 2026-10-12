package ma.wcupatlas.modules;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * Registers the shared Testcontainers {@code postgres:17} datasource into any
 * test context (T7.1 slices, T7.2 web slices via their services' needs, and
 * T7.3/full-context {@code @SpringBootTest}s).
 *
 * <p>A {@link DynamicPropertyRegistrar} bean is used instead of a
 * {@code @DynamicPropertySource} method because registrar beans are discovered
 * from the context itself — they work from an {@code @Import} on any base
 * class or concrete test, independent of test-class reflection.
 *
 * <p>The registrar runs before regular singletons — exactly early enough for
 * DataSource auto-configuration. {@link TestPostgres#get()} starts the shared
 * container on first use only; one container serves the whole suite.
 */
@Configuration(proxyBeanMethods = false)
public class PostgresProperties {

	@Bean
	DynamicPropertyRegistrar postgresDataSource() {
		return registry -> {
			var postgres = TestPostgres.get();
			registry.add("spring.datasource.url", postgres::getJdbcUrl);
			registry.add("spring.datasource.username", postgres::getUsername);
			registry.add("spring.datasource.password", postgres::getPassword);
		};
	}
}
