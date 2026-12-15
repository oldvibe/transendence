package ma.wcupatlas.modules;

import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Shared singleton {@code postgres:17} container for all DB-backed tests
 * (T7.1 {@code @DataJpaTest} + T7.3 integration) — one container for the whole
 * JVM, started lazily on first use and stopped by the JVM shutdown hook.
 *
 * Same image as the project's {@code atlas-db} container (docker-compose) so
 * NUMERIC/TIMESTAMPTZ/UUID behaviour matches what V2/V3 were verified against
 * (Postgres 17 probe pattern from Phase 2).
 *
 * Flyway stays OFF for most test contexts so Hibernate creates the schema
 * (see src/test/resources/application.yml). FreshMigrationTest runs the full
 * Flyway chain separately.
 */
final class TestPostgres {

	private static final TestPostgres INSTANCE = new TestPostgres();

	private final PostgreSQLContainer container;

	private TestPostgres() {
		container = new PostgreSQLContainer("postgres:17");
		container.start();
	}

	static PostgreSQLContainer get() {
		return INSTANCE.container;
	}
}
