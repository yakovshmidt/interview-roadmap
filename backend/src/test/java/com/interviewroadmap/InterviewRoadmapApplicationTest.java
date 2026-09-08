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
                                + "/api/v1/preview/tracks/algorithms/topics/arrays-and-lists"))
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
            select topic.resource_path, topic.resource_sha256
            from topic
            join track on track.id = topic.track_id
            where track.key = 'algorithms'
              and topic.kind = 'MATERIAL'
              and topic.resource_path is not null
            order by topic.position
            """,
            (resultSet, rowNumber) ->
                new SeededResource(
                    resultSet.getString("resource_path"), resultSet.getString("resource_sha256")));

    assertThat(seededResources).hasSize(15);
    for (SeededResource seededResource : seededResources) {
      assertThat(seededResource.checksum())
          .isEqualTo(sha256ClassPathResource(seededResource.path()));
    }
    assertThat(
            jdbcTemplate.queryForList(
                """
                select child.key
                from topic child
                join topic parent on parent.id = child.parent_topic_id
                where parent.key = 'foundations'
                order by child.position
                """,
                String.class))
        .containsExactly("leetcode-problem-solving", "time-complexity", "space-complexity");
    assertThat(
            jdbcTemplate.queryForList(
                """
                select parent.key || ':' || child.key
                from topic child
                join topic parent on parent.id = child.parent_topic_id
                join track on track.id = parent.track_id
                where track.key = 'algorithms'
                  and parent.key <> 'foundations'
                order by parent.position, child.position
                """,
                String.class))
        .containsExactly(
            "arrays-strings-and-hashing:arrays-and-lists",
            "arrays-strings-and-hashing:map",
            "arrays-strings-and-hashing:strings",
            "arrays-strings-and-hashing:two-pointers",
            "arrays-strings-and-hashing:sliding-window",
            "arrays-strings-and-hashing:prefix-sums",
            "arrays-strings-and-hashing:binary-search",
            "stacks-queues-and-heaps:stack-and-queue",
            "stacks-queues-and-heaps:monotonic-stack",
            "stacks-queues-and-heaps:monotonic-queue",
            "stacks-queues-and-heaps:heap-priority-queue",
            "stacks-queues-and-heaps:top-k-and-two-heaps",
            "recursion-and-exhaustive-search:recursion-fundamentals",
            "recursion-and-exhaustive-search:divide-and-conquer",
            "recursion-and-exhaustive-search:backtracking",
            "sorting-and-ordering:sorting-fundamentals",
            "sorting-and-ordering:merge-sort",
            "sorting-and-ordering:quick-sort",
            "sorting-and-ordering:heap-sort",
            "sorting-and-ordering:quickselect",
            "sorting-and-ordering:intervals",
            "trees-and-tries:trees",
            "trees-and-tries:depth-first-tree-traversal",
            "trees-and-tries:breadth-first-tree-traversal",
            "trees-and-tries:binary-search-trees",
            "trees-and-tries:tries",
            "graph-algorithms:graphs",
            "graph-algorithms:graph-traversal",
            "graph-algorithms:topological-sorting",
            "graph-algorithms:union-find",
            "graph-algorithms:shortest-paths",
            "optimization-techniques:greedy",
            "optimization-techniques:dynamic-programming",
            "optimization-techniques:multidimensional-dynamic-programming",
            "interview-practice:coding-mocks");

    UUID trackId =
        jdbcTemplate.queryForObject(
            """
            insert into track (key, title, availability, position)
            values ('test-algorithms', 'Test Algorithms', 'ACTIVE', 2)
            returning id
            """,
            UUID.class);

    assertThat(trackId).isNotNull();
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into topic (
                      track_id, key, title, description, availability, position,
                      kind, resource_path, resource_sha256
                    ) values (?, 'unsafe-topic', 'Unsafe', 'Unsafe path', 'ACTIVE', 1, 'MATERIAL',
                      'curriculum/../application.yml', ?)
                    """,
                    trackId,
                    "a".repeat(64)))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID topicId =
        jdbcTemplate.queryForObject(
            """
            insert into topic (
              track_id, key, title, description, availability, position,
              kind, resource_path, resource_sha256
            ) values (?, 'arrays-and-lists', 'Arrays & Lists', 'Foundations', 'ACTIVE', 1, 'MATERIAL',
              'curriculum/test-algorithms/arrays-and-lists/material.yaml', ?)
            returning id
            """,
            UUID.class,
            trackId,
            "a".repeat(64));

    assertThat(topicId).isNotNull();

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into topic (
                      track_id, parent_topic_id, key, title, description, availability, position,
                      kind, resource_path, resource_sha256
                    ) values (?, ?, 'invalid-child', 'Invalid child', 'Invalid child', 'ACTIVE', 1,
                      'MATERIAL', 'curriculum/test-algorithms/invalid-child/material.yaml', ?)
                    """,
                    trackId,
                    topicId,
                    "a".repeat(64)))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID firstSectionId = insertSection(trackId, "first-section", 2);
    UUID secondSectionId = insertSection(trackId, "second-section", 3);
    jdbcTemplate.update(
        "update topic set parent_topic_id = ?, position = 1 where id = ?",
        secondSectionId,
        firstSectionId);
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "update topic set parent_topic_id = ?, position = 1 where id = ?",
                    firstSectionId,
                    secondSectionId))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void migratesIdentityAndAccessSchema() {
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    """
                    insert into app_user (email, display_name, status)
                    values ('Learner@Example.com', 'Learner', 'ACTIVE')
                    """))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID userId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values ('learner@example.com', 'Learner', 'ACTIVE')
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

    assertThatThrownBy(
            () ->
                jdbcTemplate.update("update app_user set status = 'APPROVED' where id = ?", userId))
        .isInstanceOf(DataIntegrityViolationException.class);

    UUID secondUserId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values ('second-learner@example.com', 'Second learner', 'ACTIVE')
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

  private UUID insertSection(UUID trackId, String key, int position) {
    return jdbcTemplate.queryForObject(
        """
        insert into topic (
          track_id, key, title, description, availability, position, kind
        ) values (?, ?, ?, ?, 'ACTIVE', ?, 'SECTION')
        returning id
        """,
        UUID.class,
        trackId,
        key,
        key,
        key,
        position);
  }

  @Test
  void loadsTheSeededTopicContent() {
    assertThat(topicContentService.findContent("algorithms", "foundations")).isEmpty();
    assertThat(topicContentService.findContent("algorithms", "leetcode-problem-solving"))
        .hasValueSatisfying(
            content -> {
              assertThat(content.article().title())
                  .isEqualTo("How to Solve LeetCode Problems Effectively");
              assertThat(content.problems()).isEmpty();
              assertThat(content.quiz()).isNull();
              assertThat(content.outroMarkdown()).isNull();
              assertThat(content.resources()).isEmpty();
            });
    assertThat(topicContentService.findContent("algorithms", "arrays-and-lists"))
        .hasValueSatisfying(
            content -> {
              assertThat(content.article().title()).isEqualTo("Arrays & Lists");
              assertThat(content.problems()).hasSize(19);
              assertThat(content.quiz().questions()).hasSize(4);
            });
    assertThat(topicContentService.findContent("algorithms", "strings")).isEmpty();
    assertThat(topicContentService.findContent("algorithms", "unknown-topic")).isEmpty();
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
