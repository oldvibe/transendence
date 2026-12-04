package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class FreshMigrationTest {
    @Test
    void allMigrationsApplyToAnEmptyPostgresSchema() {
        var postgres = TestPostgres.get();
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        Flyway flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .schemas(schema)
            .defaultSchema(schema)
            .locations("classpath:db/migration")
            .load();
        var result = flyway.migrate();
        assertThat(result.migrationsExecuted).isEqualTo(19);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("19");
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }
}
