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
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ClassPathResource;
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
  void migratesTheResourceBackedCatalogueSchema() throws IOException, NoSuchAlgorithmException {
    String seededResourcePath =
        jdbcTemplate.queryForObject(
            """
            select revision.resource_path
            from learning_module_revision revision
            join learning_module module on module.id = revision.module_id
            join learning_track track on track.id = module.track_id
            where track.slug = 'algorithms'
              and module.slug = 'arrays-and-lists'
              and revision.revision_number = 1
              and revision.status = 'DRAFT'
            """,
            String.class);
    String seededChecksum =
        jdbcTemplate.queryForObject(
            """
            select revision.resource_sha256
            from learning_module_revision revision
            join learning_module module on module.id = revision.module_id
            join learning_track track on track.id = module.track_id
            where track.slug = 'algorithms'
              and module.slug = 'arrays-and-lists'
              and revision.revision_number = 1
              and revision.status = 'DRAFT'
            """,
            String.class);

    assertThat(seededResourcePath)
        .isEqualTo("curriculum/algorithms/arrays-and-lists/v1/material.yaml");
    assertThat(seededChecksum).isEqualTo(sha256ClassPathResource(seededResourcePath));

    UUID trackId =
        jdbcTemplate.queryForObject(
            """
            insert into learning_track (slug, title, kind, availability, position)
            values ('test-algorithms', 'Test Algorithms', 'CURRICULUM', 'ACTIVE', 1)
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

  @Test
  void loadsTheSeededTopicContentByExactVersion() {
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
}
