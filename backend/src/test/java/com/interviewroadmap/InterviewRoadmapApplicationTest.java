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

    assertThat(
            jdbcTemplate.queryForList(
                """
                select section.key
                from topic section
                join track on track.id = section.track_id
                where track.key = 'system-design'
                  and section.parent_topic_id is null
                order by section.position
                """,
                String.class))
        .containsExactly(
            "design-foundations",
            "client-to-server",
            "data-storage",
            "scaling-data",
            "caching-and-content-delivery",
            "asynchronous-processing",
            "distributed-system-patterns",
            "reliability-and-resilience",
            "observability-and-security",
            "design-exercises");
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from topic material
                join track on track.id = material.track_id
                where track.key = 'system-design'
                  and material.kind = 'MATERIAL'
                  and material.availability = 'COMING_SOON'
                  and material.resource_path is null
                  and material.resource_sha256 is null
                """,
                Integer.class))
        .isEqualTo(64);
    assertThat(
            jdbcTemplate.queryForList(
                """
                select parent.key || ':' || child.key
                from topic child
                join topic parent on parent.id = child.parent_topic_id
                join track on track.id = parent.track_id
                where track.key = 'system-design'
                order by parent.position, child.position
                """,
                String.class))
        .containsExactly(
            "design-foundations:system-design-interview-process",
            "design-foundations:functional-requirements",
            "design-foundations:non-functional-requirements",
            "design-foundations:back-of-the-envelope-estimation",
            "design-foundations:api-design",
            "design-foundations:data-modeling",
            "client-to-server:dns",
            "client-to-server:network-protocols",
            "client-to-server:persistent-connections-and-websockets",
            "client-to-server:forward-and-reverse-proxies",
            "client-to-server:api-gateway",
            "client-to-server:load-balancing",
            "client-to-server:service-discovery",
            "data-storage:relational-databases",
            "data-storage:nosql-databases",
            "data-storage:indexes-and-query-patterns",
            "data-storage:transactions-and-isolation-levels",
            "data-storage:object-and-blob-storage",
            "data-storage:choosing-the-right-storage",
            "scaling-data:database-replication",
            "scaling-data:partitioning-and-sharding",
            "scaling-data:consistency-models",
            "scaling-data:cap-theorem",
            "scaling-data:consistent-hashing",
            "scaling-data:distributed-id-generation",
            "caching-and-content-delivery:caching-fundamentals",
            "caching-and-content-delivery:cache-strategies",
            "caching-and-content-delivery:cache-invalidation",
            "caching-and-content-delivery:distributed-caches",
            "caching-and-content-delivery:content-delivery-networks",
            "asynchronous-processing:background-jobs",
            "asynchronous-processing:message-queues",
            "asynchronous-processing:publish-subscribe",
            "asynchronous-processing:event-streaming",
            "asynchronous-processing:delivery-guarantees",
            "asynchronous-processing:idempotency",
            "distributed-system-patterns:distributed-coordination",
            "distributed-system-patterns:leader-election",
            "distributed-system-patterns:distributed-locks",
            "distributed-system-patterns:transactional-outbox",
            "distributed-system-patterns:saga-pattern",
            "distributed-system-patterns:rate-limiting",
            "reliability-and-resilience:timeouts",
            "reliability-and-resilience:retries-and-exponential-backoff",
            "reliability-and-resilience:circuit-breakers",
            "reliability-and-resilience:fault-isolation",
            "reliability-and-resilience:health-checks-and-failover",
            "reliability-and-resilience:disaster-recovery",
            "reliability-and-resilience:multi-region-systems",
            "observability-and-security:metrics-logs-and-traces",
            "observability-and-security:monitoring-and-alerting",
            "observability-and-security:sli-slo-and-sla",
            "observability-and-security:capacity-planning-and-cost",
            "observability-and-security:authentication-and-authorization",
            "observability-and-security:encryption-and-secrets",
            "observability-and-security:abuse-prevention",
            "design-exercises:design-url-shortener",
            "design-exercises:design-rate-limiter",
            "design-exercises:design-notification-system",
            "design-exercises:design-chat-application",
            "design-exercises:design-news-feed",
            "design-exercises:design-file-storage-system",
            "design-exercises:design-search-and-autocomplete",
            "design-exercises:design-video-streaming-platform");
    assertThat(
            jdbcTemplate.queryForList(
                """
                select section.key
                from topic section
                join track on track.id = section.track_id
                where track.key = 'behavioral'
                  and section.parent_topic_id is null
                order by section.position
                """,
                String.class))
        .containsExactly("behavioral-foundations", "non-star-questions", "star-questions");
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from topic material
                join track on track.id = material.track_id
                where track.key = 'behavioral'
                  and material.kind = 'MATERIAL'
                  and material.availability = 'COMING_SOON'
                  and material.resource_path is null
                  and material.resource_sha256 is null
                """,
                Integer.class))
        .isEqualTo(41);
    assertThat(
            jdbcTemplate.queryForList(
                """
                select parent.key || ':' || child.key
                from topic child
                join topic parent on parent.id = child.parent_topic_id
                join track on track.id = parent.track_id
                where track.key = 'behavioral'
                order by parent.position, child.position
                """,
                String.class))
        .containsExactly(
            "behavioral-foundations:behavioral-interview-fundamentals",
            "behavioral-foundations:what-star-means",
            "behavioral-foundations:choosing-the-right-answer-format",
            "behavioral-foundations:building-a-story-bank",
            "behavioral-foundations:structuring-a-star-answer",
            "behavioral-foundations:delivery-timing-and-reflection",
            "non-star-questions:tell-me-about-yourself",
            "non-star-questions:current-role-and-responsibilities",
            "non-star-questions:why-this-company-and-role",
            "non-star-questions:why-leaving-current-job",
            "non-star-questions:career-goals-and-next-role",
            "non-star-questions:strengths",
            "non-star-questions:weaknesses",
            "non-star-questions:what-makes-you-stand-out",
            "non-star-questions:how-others-describe-you",
            "non-star-questions:ideal-workplace",
            "non-star-questions:motivation",
            "non-star-questions:feedback-and-self-awareness",
            "star-questions:achievement-you-are-proud-of",
            "star-questions:favorite-or-impactful-project",
            "star-questions:project-from-scratch-to-production",
            "star-questions:leadership-and-influence",
            "star-questions:mentorship-and-developing-others",
            "star-questions:building-trust",
            "star-questions:conflict-resolution-and-escalation",
            "star-questions:disagreement-and-stakeholder-pushback",
            "star-questions:difficult-manager-or-teammate",
            "star-questions:addressing-underperformance",
            "star-questions:failure-and-recovery",
            "star-questions:missing-a-commitment",
            "star-questions:difficult-project-and-retrospective",
            "star-questions:frustration-and-setbacks",
            "star-questions:ambiguity-and-unknown-situations",
            "star-questions:troubleshooting-beyond-usual-approach",
            "star-questions:prioritizing-competing-tasks",
            "star-questions:calculated-risk-under-time-pressure",
            "star-questions:challenging-the-status-quo",
            "star-questions:creativity-and-innovation",
            "star-questions:decision-making",
            "star-questions:handling-stress",
            "star-questions:ethical-ambiguity");
    assertThat(
            jdbcTemplate.queryForList(
                """
                select parent.key || ':' || child.key
                from topic child
                join topic parent on parent.id = child.parent_topic_id
                join track on track.id = parent.track_id
                where track.key = 'cv'
                order by child.position
                """,
                String.class))
        .containsExactly(
            "cv-foundations:cv-fundamentals",
            "cv-foundations:cv-structure-and-hierarchy",
            "cv-foundations:professional-summary",
            "cv-foundations:experience-and-impact",
            "cv-foundations:skills-and-keywords",
            "cv-foundations:tailoring-for-a-role",
            "cv-foundations:final-review");
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from topic material
                join track on track.id = material.track_id
                where track.key = 'cv'
                  and material.kind = 'MATERIAL'
                  and material.availability = 'COMING_SOON'
                  and material.resource_path is null
                  and material.resource_sha256 is null
                """,
                Integer.class))
        .isEqualTo(7);
    assertThat(
            jdbcTemplate.queryForList(
                """
                select section.key
                from topic section
                join track on track.id = section.track_id
                where track.key = 'job-search'
                  and section.parent_topic_id is null
                order by section.position
                """,
                String.class))
        .containsExactly(
            "define-your-target",
            "prioritize-companies",
            "application-strategy",
            "hiring-process",
            "interview-types",
            "running-your-pipeline",
            "offers");
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from topic material
                join track on track.id = material.track_id
                where track.key = 'job-search'
                  and material.kind = 'MATERIAL'
                  and material.availability = 'COMING_SOON'
                  and material.resource_path is null
                  and material.resource_sha256 is null
                """,
                Integer.class))
        .isEqualTo(30);
    assertThat(
            jdbcTemplate.queryForList(
                """
                select parent.key || ':' || child.key
                from topic child
                join topic parent on parent.id = child.parent_topic_id
                join track on track.id = parent.track_id
                where track.key = 'job-search'
                order by parent.position, child.position
                """,
                String.class))
        .containsExactly(
            "define-your-target:define-your-desired-role",
            "define-your-target:choose-your-target-level",
            "define-your-target:build-a-company-list",
            "prioritize-companies:research-companies",
            "prioritize-companies:divide-companies-into-tiers",
            "prioritize-companies:choose-practice-and-priority-companies",
            "application-strategy:direct-applications",
            "application-strategy:referrals",
            "application-strategy:working-with-recruiters",
            "application-strategy:networking-and-outreach",
            "application-strategy:application-tracking",
            "hiring-process:cv-screening",
            "hiring-process:recruiter-screening",
            "hiring-process:online-assessment",
            "hiring-process:technical-screening",
            "hiring-process:onsite-or-virtual-loop",
            "hiring-process:hiring-committee",
            "hiring-process:team-matching",
            "interview-types:coding-interview",
            "interview-types:system-design-interview",
            "interview-types:behavioral-interview",
            "interview-types:project-deep-dive",
            "interview-types:role-specific-interview",
            "running-your-pipeline:schedule-companies-strategically",
            "running-your-pipeline:keep-processes-active",
            "running-your-pipeline:record-questions-and-feedback",
            "running-your-pipeline:rejections-and-follow-ups",
            "offers:evaluate-an-offer",
            "offers:compare-opportunities",
            "offers:negotiation");

    UUID trackId =
        jdbcTemplate.queryForObject(
            """
            insert into track (key, title, availability, position)
            values ('test-algorithms', 'Test Algorithms', 'ACTIVE', 200)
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
