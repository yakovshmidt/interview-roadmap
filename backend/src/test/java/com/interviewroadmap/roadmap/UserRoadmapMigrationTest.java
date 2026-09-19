package com.interviewroadmap.roadmap;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class UserRoadmapMigrationTest {

  @Container static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  @Test
  void backfillsTheDefaultGraphForUsersCreatedBeforeV16() throws Exception {
    String schema = "roadmap_upgrade_" + UUID.randomUUID().toString().replace("-", "");
    Flyway.configure()
        .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
        .schemas(schema)
        .defaultSchema(schema)
        .target(MigrationVersion.fromVersion("15"))
        .load()
        .migrate();

    UUID existingUserId = UUID.randomUUID();
    try (var connection =
            DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        var statement = connection.createStatement()) {
      statement.execute("set search_path to " + schema);
      statement.executeUpdate(
          "insert into app_user (id, email, display_name, status) values ('"
              + existingUserId
              + "', 'existing@example.com', 'Existing User', 'ACTIVE')");
      statement.executeUpdate(
          "insert into user_role (user_id, role) values ('" + existingUserId + "', 'ADMIN')");
    }

    Flyway.configure()
        .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
        .schemas(schema)
        .defaultSchema(schema)
        .load()
        .migrate();

    try (var connection =
            DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        var statement = connection.createStatement()) {
      statement.execute("set search_path to " + schema);
      try (var result =
          statement.executeQuery(
              "select count(*) from user_roadmap_edge where user_id = '" + existingUserId + "'")) {
        assertThat(result.next()).isTrue();
        assertThat(result.getInt(1)).isEqualTo(5);
      }
      try (var result =
          statement.executeQuery(
              "select terminal, count(*) from user_roadmap_terminal_edge where user_id = '"
                  + existingUserId
                  + "' group by terminal order by terminal")) {
        assertThat(result.next()).isTrue();
        assertThat(result.getString(1)).isEqualTo("END");
        assertThat(result.getInt(2)).isOne();
        assertThat(result.next()).isTrue();
        assertThat(result.getString(1)).isEqualTo("START");
        assertThat(result.getInt(2)).isOne();
      }
      try (var result =
          statement.executeQuery(
              "select count(*) from user_roadmap_node_position where user_id = '"
                  + existingUserId
                  + "'")) {
        assertThat(result.next()).isTrue();
        assertThat(result.getInt(1)).isEqualTo(5);
      }
    }
  }
}
