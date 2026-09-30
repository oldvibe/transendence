package ma.wcupatlas.modules;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Base for T7.1 repository slices ({@code @DataJpaTest}) — T7.1.
 *
 * <p>Real Postgres 17 via the shared Testcontainers singleton
 * ({@link TestPostgres}); Flyway is off (V1 still a placeholder — see
 * src/test/resources/application.yml), Hibernate creates the schema
 * (create-drop) and drops it when the context closes.
 *
 * <p>Datasource properties come from the {@link PostgresProperties} registrar
 * bean ({@code @Import}ed here) rather than a {@code @DynamicPropertySource}
 * method: registrar beans are discovered from the context itself, so a base
 * class works the same for every concrete test class.
 *
 * <p>{@code REPLACE NONE} keeps {@code @AutoConfigureTestDatabase} registered
 * (its Boot-4 package) while disabling the embedded-DB swap — without it the
 * slice would try to replace the container's datasource with H2.
 *
 * <p>No test-level transaction: each repository call runs in its own
 * transaction, fixtures commit immediately, and {@link #cleanTables()} deletes
 * every row between tests (children before cities — FKs have no cascade).
 */
@DataJpaTest(showSql = false, properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
public abstract class CatalogDataJpaTest {

	@Autowired
	protected JdbcTemplate jdbc;

	/**
	 * Saves a fixture in its own committed transaction (repository methods are
	 * transactional) so the repository under test — and its predicates — run
	 * against committed data on a separate connection, like the real API does.
	 */
	protected <T, ID> T persist(JpaRepository<T, ID> repository, T entity) {
		return repository.saveAndFlush(entity);
	}

	// FK-safe order: catalog rows + matches reference cities (no cascade).
	@BeforeEach
	@AfterEach
	void cleanTables() {
		jdbc.update("DELETE FROM hotels");
		jdbc.update("DELETE FROM restaurants");
		jdbc.update("DELETE FROM transport");
		jdbc.update("DELETE FROM places");
		jdbc.update("DELETE FROM matches");
		jdbc.update("DELETE FROM cities");
	}
}
