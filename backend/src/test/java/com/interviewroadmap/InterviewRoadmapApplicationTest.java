package com.interviewroadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.interviewroadmap.catalog.service.TopicContentService;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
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
  private final TopicContentService topicContentService;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  @Autowired
  InterviewRoadmapApplicationTest(
      @LocalServerPort int port,
      JdbcTemplate jdbcTemplate,
      TopicContentService topicContentService) {
    this.healthEndpoint = URI.create("http://localhost:" + port + "/actuator/health");
    this.jdbcTemplate = jdbcTemplate;
    this.topicContentService = topicContentService;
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
  void doesNotExposeTheLocalContentPreviewWithoutThePreviewProfile()
      throws IOException, InterruptedException {
    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(
                        URI.create(
                            "http://localhost:"
                                + healthEndpoint.getPort()
                                + "/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/1"))
                    .GET()
                    .build(),
                HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(HttpStatus.NOT_FOUND.value());
  }

  @Test
  void migratesTheResourceBackedCatalogueSchema() throws IOException, NoSuchAlgorithmException {
    List<SeededResource> seededResources =
        jdbcTemplate.query(
            """
            select version.resource_path, version.resource_sha256
            from learning_module_version version
            join learning_module module on module.id = version.module_id
            join learning_track track on track.id = module.track_id
            where track.key = 'algorithms'
              and version.version_number = 1
              and version.status = 'DRAFT'
            order by module.position
            """,
            (resultSet, rowNumber) ->
                new SeededResource(
                    resultSet.getString("resource_path"), resultSet.getString("resource_sha256")));

    assertThat(seededResources).hasSize(15);
    for (SeededResource seededResource : seededResources) {
      assertThat(seededResource.checksum())
          .isEqualTo(sha256ClassPathResource(seededResource.path()));
    }

    UUID trackId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_track (key, title, kind, availability, position)
            values ('test-algorithms', 'Test Algorithms', 'CURRICULUM', 'ACTIVE', 1)
            returning id
            """,
            UUID.class);

    assertThat(trackId).isNotNull();
    UUID moduleId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_module (track_id, key, title, description, position)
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
                    insert into learning_module_version (
                      module_id, version_number, status, resource_path, resource_sha256
                    ) values (?, 1, 'DRAFT', 'curriculum/../application.yml', ?)
                    """,
                    moduleId,
                    "a".repeat(64)))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID versionId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_module_version (
              module_id, version_number, status, resource_path, resource_sha256
            ) values (?, 1, 'DRAFT', 'curriculum/algorithms/arrays-and-lists/v1/material.yaml', ?)
            returning id
            """,
            UUID.class,
            moduleId,
            "a".repeat(64));

    assertThat(versionId).isNotNull();
  }

  @Test
  void migratesIdentityAndAccessSchema() {
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into app_user (email, display_name, status)
                    values ('Learner@Example.com', 'Learner', 'PENDING')
                    """))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID userId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values ('learner@example.com', 'Learner', 'PENDING')
            returning id
            """,
            UUID.class);

    assertThat(userId).isNotNull();
    assertThat(
            jdbcTemplate.update(
                """
                insert into external_identity (user_id, provider, issuer, subject, email_at_login)
                values (?, 'GOOGLE', 'https://accounts.google.com', 'google-subject-1', 'learner@example.com')
                """,
                userId))
        .isEqualTo(1);
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into user_role (user_id, role)
                    values (?, 'AUTHOR')
                    """,
                    userId))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThat(
            jdbcTemplate.update(
                """
                insert into user_role (user_id, role)
                values (?, 'USER')
                """,
                userId))
        .isEqualTo(1);

    UUID accessRequestId =
        jdbcTemplate.queryForObject(
            """
            insert into access_request (user_id, status)
            values (?, 'PENDING')
            returning id
            """,
            UUID.class,
            userId);

    assertThat(accessRequestId).isNotNull();
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into access_request (user_id, status)
                    values (?, 'PENDING')
                    """,
                    userId))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    update access_request
                    set status = 'APPROVED', resolved_at = current_timestamp, resolved_by = ?
                    where id = ?
                    """,
                    userId,
                    accessRequestId))
        .isInstanceOf(DataAccessException.class);

    UUID nonAdminId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values ('non-admin@example.com', 'Non-admin', 'ACTIVE')
            returning id
            """,
            UUID.class);
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    update access_request
                    set status = 'APPROVED', resolved_at = current_timestamp, resolved_by = ?
                    where id = ?
                    """,
                    nonAdminId,
                    accessRequestId))
        .isInstanceOf(DataAccessException.class);

    UUID adminId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values ('admin@example.com', 'Administrator', 'ACTIVE')
            returning id
            """,
            UUID.class);
    assertThat(
            jdbcTemplate.update(
                """
                insert into user_role (user_id, role)
                values (?, 'ADMIN')
                """,
                adminId))
        .isEqualTo(1);
    assertThat(
            jdbcTemplate.update(
                """
                update access_request
                set status = 'APPROVED', resolved_at = current_timestamp, resolved_by = ?
                where id = ?
                """,
                adminId,
                accessRequestId))
        .isEqualTo(1);
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    update access_request
                    set user_id = ?
                    where id = ?
                    """,
                    adminId,
                    accessRequestId))
        .isInstanceOf(DataAccessException.class);
    assertThat(
            jdbcTemplate.update(
                """
                insert into access_request (user_id, status)
                values (?, 'PENDING')
                """,
                userId))
        .isEqualTo(1);

    UUID secondUserId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values ('second-learner@example.com', 'Second learner', 'PENDING')
            returning id
            """,
            UUID.class);

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into external_identity (user_id, provider, issuer, subject, email_at_login)
                    values (?, 'GOOGLE', 'https://accounts.google.com', 'google-subject-1', 'learner@example.com')
                    """,
                    secondUserId))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void loadsTheSeededTopicContentByExactVersion() {
    assertThat(topicContentService.findContent("algorithms", "leetcode-problem-solving", 1))
        .hasValueSatisfying(
            content -> {
              assertThat(content.article().title())
                  .isEqualTo("How to Solve LeetCode Problems Effectively");
              assertThat(content.problems()).isEmpty();
              assertThat(content.quiz()).isNull();
              assertThat(content.outroMarkdown()).isNull();
              assertThat(content.resources()).isEmpty();
            });
    assertThat(topicContentService.findContent("algorithms", "arrays-and-lists", 1))
        .hasValueSatisfying(
            content -> {
              assertThat(content.article().title()).isEqualTo("Arrays & Lists");
              assertThat(content.problems()).hasSize(19);
              assertThat(content.quiz().questions()).hasSize(4);
            });
    assertThat(topicContentService.findContent("algorithms", "arrays-and-lists", 2)).isEmpty();
  }

  private String sha256ClassPathResource(String path) throws IOException, NoSuchAlgorithmException {
    ClassPathResource resource = new ClassPathResource(path);

    assertThat(resource.exists()).isTrue();
    try (InputStream stream = resource.getInputStream()) {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));
    }
  }

  private record SeededResource(String path, String checksum) {}
}
