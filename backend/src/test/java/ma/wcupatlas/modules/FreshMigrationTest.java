package ma.wcupatlas.modules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
        assertThat(result.migrationsExecuted).isEqualTo(32);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("32");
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
                assertThat(rows.getString(1)).isEqualTo("/assets/images/cities/agadir-port.webp");
            }
            assertThat(count(statement, "information_schema.tables WHERE table_schema = '" + schema
                + "' AND table_name = 'reviews'")).isZero();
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

    @Test
    void friendsAndGlobalChatConstraintsAreEnforcedByTheSchema() throws Exception {
        var postgres = TestPostgres.get();
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        Flyway flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .schemas(schema).defaultSchema(schema).locations("classpath:db/migration").load();
        flyway.migrate();

        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");

            try (var rows = statement.executeQuery("SELECT id, type, title FROM conversations WHERE type = 'GLOBAL'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("00000000-0000-4000-8000-000000000001");
                assertThat(rows.getString(3)).isEqualTo("Global chat");
                assertThat(rows.next()).isFalse();
            }
            assertThatThrownBy(() -> statement.executeUpdate(
                "INSERT INTO conversations (id, type, title, created_at) VALUES ('"
                    + UUID.randomUUID() + "', 'GROUP', 'unused', now())"))
                .as("V31 allows only the GLOBAL conversation type")
                .isInstanceOf(java.sql.SQLException.class);

            UUID alice = UUID.randomUUID();
            UUID bob = UUID.randomUUID();
            statement.executeUpdate("INSERT INTO users (id, created_at) VALUES ('" + alice + "', now())");
            statement.executeUpdate("INSERT INTO users (id, created_at) VALUES ('" + bob + "', now())");

            assertThatThrownBy(() -> statement.executeUpdate(
                "INSERT INTO friends (id, requester_id, addressee_id, status, created_at) VALUES ('"
                    + UUID.randomUUID() + "', '" + alice + "', '" + alice + "', 'PENDING', now())"))
                .as("a user cannot be their own friend")
                .isInstanceOf(java.sql.SQLException.class);

            UUID friendship = UUID.randomUUID();
            statement.executeUpdate("INSERT INTO friends (id, requester_id, addressee_id, status, created_at) VALUES ('"
                + friendship + "', '" + alice + "', '" + bob + "', 'PENDING', now())");
            assertThatThrownBy(() -> statement.executeUpdate(
                "INSERT INTO friends (id, requester_id, addressee_id, status, created_at) VALUES ('"
                    + UUID.randomUUID() + "', '" + bob + "', '" + alice + "', 'PENDING', now())"))
                .as("a pair of users has at most one friendship row in either direction")
                .isInstanceOf(java.sql.SQLException.class);
            assertThatThrownBy(() -> statement.executeUpdate(
                "UPDATE friends SET status = 'UNKNOWN' WHERE id = '" + friendship + "'"))
                .as("only PENDING, ACCEPTED and REJECTED are valid friendship states")
                .isInstanceOf(java.sql.SQLException.class);
            statement.executeUpdate("UPDATE friends SET status = 'REJECTED' WHERE id = '" + friendship + "'");

            UUID messageId = UUID.randomUUID();
            statement.executeUpdate("INSERT INTO chat_messages (id, conversation_id, sender_id, content, created_at) VALUES ('"
                + messageId + "', '00000000-0000-4000-8000-000000000001', '" + alice + "', 'hello', now())");
            statement.executeUpdate("DELETE FROM users WHERE id = '" + alice + "'");
            try (var rows = statement.executeQuery("SELECT count(*) FROM chat_messages WHERE id = '" + messageId + "'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getInt(1)).isZero();
            }
        }
    }

    /** V32 renames the later of two channels with the same name and no city, then forbids new ones. */
    @Test
    void channelsWithoutACityCannotShareAName() throws Exception {
        var postgres = TestPostgres.get();
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        migrate(postgres, schema, "31");
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + schema + "\"");
            UUID older = UUID.randomUUID();
            UUID newer = UUID.randomUUID();
            statement.executeUpdate("INSERT INTO community_channels (id, name, created_at) VALUES ('" + newer + "', 'Fans', now())");
            statement.executeUpdate("INSERT INTO community_channels (id, name, created_at) VALUES ('" + older + "', 'Fans', now() - interval '1 day')");

            migrate(postgres, schema, "32");

            assertThat(count(statement, "community_channels WHERE id = '" + older + "' AND name = 'Fans'")).isEqualTo(1);
            assertThat(count(statement, "community_channels WHERE id = '" + newer + "' AND name LIKE 'Fans _%'")).isEqualTo(1);
            assertThatThrownBy(() -> statement.executeUpdate(
                "INSERT INTO community_channels (name, created_at) VALUES ('Fans', now())"))
                .isInstanceOf(java.sql.SQLException.class)
                .extracting("SQLState").isEqualTo("23505");
            String city = "(SELECT id FROM cities WHERE slug = 'rabat')";
            statement.executeUpdate("INSERT INTO community_channels (name, city_id, created_at) VALUES ('Fans', " + city + ", now())");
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
