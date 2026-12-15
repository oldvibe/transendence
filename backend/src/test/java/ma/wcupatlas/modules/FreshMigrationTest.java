package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.sql.DriverManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class FreshMigrationTest {
    @Test
    void cityImagesMigrationPreservesExistingImageUrls() throws Exception {
        var postgres = TestPostgres.get();
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        Flyway before = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .schemas(schema).defaultSchema(schema).locations("classpath:db/migration").target("27").load();
        before.migrate();
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");
            statement.executeUpdate("UPDATE cities SET image_url = 'https://example.org/existing.jpg' WHERE slug = 'rabat'");
        }
        Flyway latest = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .schemas(schema).defaultSchema(schema).locations("classpath:db/migration").load();
        latest.migrate();
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");
            try (var rows = statement.executeQuery("SELECT image_url FROM cities WHERE slug = 'rabat'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("https://example.org/existing.jpg");
            }
        }
    }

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
        assertThat(result.migrationsExecuted).isEqualTo(30);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("30");
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        UUID userId = UUID.randomUUID();
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");
            try (var rows = statement.executeQuery("SELECT image_url FROM cities WHERE slug = 'casablanca'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("/assets/images/cities/casablanca-skyline.webp");
            }
            try (var rows = statement.executeQuery("SELECT image_url FROM cities WHERE slug = 'agadir'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("/assets/images/cities/agadir.jpeg");
            }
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

    /** V30 keeps every seeded id, so trip items saved before it still resolve. */
    @Test
    void catalogCorrectionKeepsIdsAndLeavesNoInventedValue() throws Exception {
        var postgres = TestPostgres.get();
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        migrate(postgres, schema, "29");
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");
            statement.execute("CREATE TABLE ids_before AS SELECT id FROM hotels UNION ALL SELECT id FROM restaurants"
                + " UNION ALL SELECT id FROM places UNION ALL SELECT id FROM transport UNION ALL SELECT id FROM matches");
            migrate(postgres, schema, "30");

            assertThat(count(statement, "ids_before b WHERE NOT EXISTS (SELECT 1 FROM hotels h WHERE h.id = b.id)"
                + " AND NOT EXISTS (SELECT 1 FROM restaurants r WHERE r.id = b.id) AND NOT EXISTS (SELECT 1 FROM places p WHERE p.id = b.id)"
                + " AND NOT EXISTS (SELECT 1 FROM transport t WHERE t.id = b.id) AND NOT EXISTS (SELECT 1 FROM matches m WHERE m.id = b.id)")).isZero();
            for (String table : new String[] {"hotels", "restaurants"}) {
                assertThat(count(statement, table + " WHERE rating_avg IS NOT NULL OR rating_count <> 0")).isZero();
                assertThat(count(statement, table + " WHERE address = name")).isZero();
                assertThat(count(statement, table + " WHERE listed AND address IS NULL")).isZero();
                assertThat(count(statement, "(SELECT 1 FROM " + table + " WHERE listed GROUP BY city_id, lower(name) HAVING count(*) > 1) d")).isZero();
            }
            assertThat(count(statement, "hotels WHERE price_per_night IS NOT NULL")).isZero();
            // Every listed position is within 25 km of the centre of its own city.
            for (String table : new String[] {"hotels", "restaurants", "places"}) {
                assertThat(count(statement, "(SELECT city_id FROM " + table + " WHERE listed GROUP BY city_id) d")).isEqualTo(6);
                assertThat(count(statement, table + " i JOIN cities c ON c.id = i.city_id WHERE listed"
                    + " AND 111.2 * sqrt(power(i.latitude - c.lat, 2) + power((i.longitude - c.lon) * cos(radians(c.lat)), 2)) > 25")).isZero();
            }
            assertThat(count(statement, "matches WHERE NOT demo")).isZero();
            // The Casablanca stadium is being built in Benslimane province, not in the city.
            assertThat(count(statement, "hotels h JOIN cities c ON c.id = h.city_id WHERE c.slug = 'casablanca' AND h.listed AND h.distance_km < 25")).isZero();
        }
    }

    private static void migrate(org.testcontainers.postgresql.PostgreSQLContainer postgres, String schema, String target) {
        Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .schemas(schema).defaultSchema(schema).locations("classpath:db/migration").target(target).load().migrate();
    }

    private static int count(java.sql.Statement statement, String fromClause) throws java.sql.SQLException {
        try (var rows = statement.executeQuery("SELECT count(*) FROM " + fromClause)) {
            rows.next();
            return rows.getInt(1);
        }
    }
}
