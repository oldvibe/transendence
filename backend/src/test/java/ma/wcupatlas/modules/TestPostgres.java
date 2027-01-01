package ma.wcupatlas.modules;

import org.testcontainers.postgresql.PostgreSQLContainer;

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
