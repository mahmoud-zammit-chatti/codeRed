package com.mahmoud.incident_service.IntegrationTesting;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class IncidentMigrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18")
            .withDatabaseName("migration_test")
            .withUsername("test")
            .withPassword("test");

    @Test
    void cleanDatabaseMigrationAddsUuidDispatchId() throws Exception {
        String schema = newSchemaName();
        Flyway flyway = createFlyway(schema, null);

        flyway.migrate();

        assertDispatchIdColumn(schema);
        assertMigrationSucceeded(schema);
    }

    @Test
    void upgradeFromVersion110PreservesDispatchedUnitId() throws Exception {
        String schema = newSchemaName();
        createFlyway(schema, MigrationVersion.fromVersion("1.10")).migrate();

        UUID incidentId = UUID.randomUUID();
        UUID dispatchedUnitId = UUID.randomUUID();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO " + schema + ".incident " +
                             "(id, title, type, location, reported_by, dispatched_unit_id) " +
                             "VALUES (?, ?, ?, ?, ?, ?)")) {
            statement.setObject(1, incidentId);
            statement.setString(2, "Migration test incident");
            statement.setString(3, "OTHER");
            statement.setString(4, "Test location");
            statement.setString(5, "12345678");
            statement.setObject(6, dispatchedUnitId);
            statement.executeUpdate();
        }

        createFlyway(schema, null).migrate();

        assertDispatchIdColumn(schema);
        assertMigrationSucceeded(schema);
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT dispatched_unit_id, dispatch_id FROM " + schema + ".incident WHERE id = ?")) {
            statement.setObject(1, incidentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getObject("dispatched_unit_id", UUID.class)).isEqualTo(dispatchedUnitId);
                assertThat(resultSet.getObject("dispatch_id")).isNull();
            }
        }
    }

    private static Flyway createFlyway(String schema, MigrationVersion target) {
        var configuration = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas(schema)
                .defaultSchema(schema)
                .locations("classpath:db/migration");
        if (target != null) {
            configuration.target(target);
        }
        return configuration.load();
    }

    private static void assertDispatchIdColumn(String schema) throws Exception {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT data_type, is_nullable FROM information_schema.columns " +
                             "WHERE table_schema = ? AND table_name = 'incident' AND column_name = 'dispatch_id'")) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getString("data_type")).isEqualTo("uuid");
                assertThat(resultSet.getString("is_nullable")).isEqualTo("YES");
                assertThat(resultSet.next()).isFalse();
            }
        }
    }

    private static void assertMigrationSucceeded(String schema) throws Exception {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT success FROM " + schema + ".flyway_schema_history WHERE version = '1.12'")) {
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getBoolean("success")).isTrue();
            }
        }
    }

    private static Connection openConnection() throws Exception {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static String newSchemaName() {
        return "incident_test_" + UUID.randomUUID().toString().replace("-", "");
    }
}