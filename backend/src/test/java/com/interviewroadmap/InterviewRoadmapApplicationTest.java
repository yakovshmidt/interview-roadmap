package com.interviewroadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InterviewRoadmapApplicationTest {

  private final URI healthEndpoint;
  private final JdbcTemplate jdbcTemplate;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  @Autowired
  InterviewRoadmapApplicationTest(@LocalServerPort int port, JdbcTemplate jdbcTemplate) {
    this.healthEndpoint = URI.create("http://localhost:" + port + "/actuator/health");
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void exposesHealthEndpoint() throws IOException, InterruptedException {
    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(healthEndpoint).GET().build(),
                HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
    assertThat(response.body()).contains("\"status\":\"UP\"");
  }

  @Test
  void migratesTheResourceBackedCatalogueSchema() {
    UUID trackId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_track (slug, title, kind, availability, position)
            values ('algorithms', 'Algorithms', 'CURRICULUM', 'ACTIVE', 1)
            returning id
            """,
            UUID.class);

    assertThat(trackId).isNotNull();
    UUID moduleId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_module (track_id, slug, title, description, position)
            values (?, 'arrays-and-lists', 'Arrays & Lists', 'Foundations', 1)
            returning id
            """,
            UUID.class,
            trackId);

    assertThat(moduleId).isNotNull();
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into learning_module_revision (
                      module_id, revision_number, status, resource_path, resource_sha256
                    ) values (?, 1, 'DRAFT', 'curriculum/../application.yml', ?)
                    """,
                    moduleId,
                    "a".repeat(64)))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID revisionId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_module_revision (
              module_id, revision_number, status, resource_path, resource_sha256
            ) values (?, 1, 'DRAFT', 'curriculum/algorithms/arrays-and-lists/v1/material.yaml', ?)
            returning id
            """,
            UUID.class,
            moduleId,
            "a".repeat(64));

    assertThat(revisionId).isNotNull();
  }
}
