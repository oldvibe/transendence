package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.sql.DriverManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class FreshMigrationTest {
    @Test
    void allMigrationsApplyToAnEmptyPostgresSchema() throws Exception {
        var postgres = TestPostgres.get();
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        Flyway flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .schemas(schema)
            .defaultSchema(schema)
            .locations("classpath:db/migration")
            .load();
        var result = flyway.migrate();
        assertThat(result.migrationsExecuted).isEqualTo(21);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("21");
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        UUID userId = UUID.randomUUID();
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");
            statement.executeUpdate("INSERT INTO users (id, created_at) VALUES ('" + userId + "', now())");
            statement.executeUpdate("INSERT INTO uploaded_images (id, content_type, content, owner_type, owner_id, user_id) VALUES ('"
                + UUID.randomUUID() + "', 'image/png', decode('01', 'hex'), 'avatar', '" + userId + "', '" + userId + "')");
            statement.executeUpdate("DELETE FROM users WHERE id = '" + userId + "'");
            try (var rows = statement.executeQuery("SELECT count(*) FROM uploaded_images WHERE user_id = '" + userId + "'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getInt(1)).isZero();
            }
        }
    }
}
