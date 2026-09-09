package com.interviewroadmap.catalog.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("local")
class LearnerTrackApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;

  @Autowired
  LearnerTrackApplicationTest(JdbcTemplate jdbcTemplate, WebApplicationContext applicationContext) {
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void requiresAnActiveUserSession() throws Exception {
    AuthenticatedUser suspended = createUser("suspended", AppUserStatus.SUSPENDED);

    mockMvc.perform(get("/api/v1/learn/tracks")).andExpect(status().isUnauthorized());
    performList(suspended).andExpect(status().isForbidden());
  }

  @Test
  void returnsAnEmptyListWithoutAnActiveGrant() throws Exception {
    AuthenticatedUser learner = createUser("no-grant", AppUserStatus.ACTIVE);
    AuthenticatedUser anotherLearner = createUser("other-grant", AppUserStatus.ACTIVE);
    grant(anotherLearner.id(), trackId("algorithms"), "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks").isArray())
        .andExpect(jsonPath("$.tracks").isEmpty());
  }

  @Test
  void returnsAllActiveTracksAndTopicsToAnAdministratorWithoutGrants() throws Exception {
    AuthenticatedUser administrator = createUser("administrator", AppUserStatus.ACTIVE);
    makeAdministrator(administrator.id());
    UUID javaTrackId = createTrack("admin-java", "Admin Java", "ACTIVE", 101);
    createTopic(javaTrackId, "admin-java-core", "Java Core", "ACTIVE", 1);

    performList(administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks[*].key", hasItem("algorithms")))
        .andExpect(jsonPath("$.tracks[*].key", hasItem("system-design")))
        .andExpect(jsonPath("$.tracks[*].key", hasItem("behavioral")))
        .andExpect(jsonPath("$.tracks[*].key", hasItem("cv")))
        .andExpect(jsonPath("$.tracks[*].key", hasItem("job-search")))
        .andExpect(jsonPath("$.tracks[*].key", hasItem("admin-java")))
        .andExpect(jsonPath("$..key", hasItem("system-design-interview-process")))
        .andExpect(jsonPath("$..key", hasItem("tell-me-about-yourself")))
        .andExpect(jsonPath("$..key", hasItem("admin-java-core")));
  }

  @Test
  void returnsGrantedActiveTracksAndTopicsInGlobalOrder() throws Exception {
    AuthenticatedUser learner = createUser("ordered", AppUserStatus.ACTIVE);
    UUID trackId = trackId("algorithms");
    grant(learner.id(), trackId, "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].key").value("algorithms"))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(9))
        .andExpect(jsonPath("$.tracks[0].topics[0].key").value("foundations"))
        .andExpect(jsonPath("$.tracks[0].topics[0].kind").value("SECTION"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children.length()").value(3))
        .andExpect(
            jsonPath("$.tracks[0].topics[0].children[0].key").value("leetcode-problem-solving"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[1].key").value("time-complexity"))
        .andExpect(jsonPath("$.tracks[0].topics[1].key").value("arrays-strings-and-hashing"))
        .andExpect(jsonPath("$.tracks[0].topics[1].kind").value("SECTION"))
        .andExpect(jsonPath("$.tracks[0].topics[1].children.length()").value(7))
        .andExpect(
            jsonPath(
                "$.tracks[0].topics[1].children[*].key",
                contains(
                    "arrays-and-lists",
                    "map",
                    "strings",
                    "two-pointers",
                    "sliding-window",
                    "prefix-sums",
                    "binary-search")))
        .andExpect(jsonPath("$.tracks[0].topics[1].children[0].availability").value("ACTIVE"))
        .andExpect(jsonPath("$.tracks[0].topics[1].children[2].availability").value("COMING_SOON"))
        .andExpect(jsonPath("$.tracks[0].topics[2].key").value("stacks-queues-and-heaps"))
        .andExpect(jsonPath("$.tracks[0].topics[3].key").value("recursion-and-exhaustive-search"))
        .andExpect(jsonPath("$.tracks[0].topics[4].key").value("sorting-and-ordering"))
        .andExpect(jsonPath("$.tracks[0].topics[5].key").value("trees-and-tries"))
        .andExpect(jsonPath("$.tracks[0].topics[6].key").value("graph-algorithms"))
        .andExpect(jsonPath("$.tracks[0].topics[7].key").value("optimization-techniques"))
        .andExpect(jsonPath("$.tracks[0].topics[8].key").value("interview-practice"))
        .andExpect(jsonPath("$.tracks[0].topics[8].children[0].key").value("coding-mocks"));
  }

  @Test
  void ignoresARevokedGrant() throws Exception {
    AuthenticatedUser learner = createUser("revoked", AppUserStatus.ACTIVE);
    grant(learner.id(), trackId("algorithms"), "REVOKED");

    performList(learner).andExpect(status().isOk()).andExpect(jsonPath("$.tracks").isEmpty());
  }

  @Test
  void returnsTheGrantedTrackWithActiveAndComingSoonTopics() throws Exception {
    AuthenticatedUser learner = createUser("java", AppUserStatus.ACTIVE);
    UUID javaTrackId = createTrack("java-backend", "Java Backend", "ACTIVE", 102);
    createTopic(javaTrackId, "spring", "Spring", "ACTIVE", 2);
    createTopic(javaTrackId, "java-core", "Java Core", "ACTIVE", 1);
    createTopic(javaTrackId, "jvm-internals", "JVM Internals", "COMING_SOON", 3);
    createTopic(javaTrackId, "java-legacy", "Java Legacy", "ARCHIVED", 4);
    grant(learner.id(), javaTrackId, "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].key").value("java-backend"))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(3))
        .andExpect(jsonPath("$.tracks[0].topics[0].key").value("java-core"))
        .andExpect(jsonPath("$.tracks[0].topics[1].key").value("spring"))
        .andExpect(jsonPath("$.tracks[0].topics[2].key").value("jvm-internals"))
        .andExpect(jsonPath("$.tracks[0].topics[2].availability").value("COMING_SOON"));
  }

  @Test
  void returnsTheGrantedSystemDesignOutlineAsComingSoon() throws Exception {
    AuthenticatedUser learner = createUser("system-design", AppUserStatus.ACTIVE);
    grant(learner.id(), trackId("system-design"), "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].key").value("system-design"))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(10))
        .andExpect(jsonPath("$.tracks[0].topics[0].key").value("design-foundations"))
        .andExpect(jsonPath("$.tracks[0].topics[0].kind").value("SECTION"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children.length()").value(6))
        .andExpect(
            jsonPath("$.tracks[0].topics[0].children[0].key")
                .value("system-design-interview-process"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[0].availability").value("COMING_SOON"))
        .andExpect(jsonPath("$.tracks[0].topics[9].key").value("design-exercises"))
        .andExpect(jsonPath("$.tracks[0].topics[9].children.length()").value(8))
        .andExpect(
            jsonPath("$.tracks[0].topics[9].children[7].key")
                .value("design-video-streaming-platform"));

    performContent(learner, "system-design", "functional-requirements")
        .andExpect(status().isNotFound());
  }

  @Test
  void returnsTheGrantedBehavioralOutlineAsComingSoon() throws Exception {
    AuthenticatedUser learner = createUser("behavioral", AppUserStatus.ACTIVE);
    grant(learner.id(), trackId("behavioral"), "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].key").value("behavioral"))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(3))
        .andExpect(jsonPath("$.tracks[0].topics[0].key").value("behavioral-foundations"))
        .andExpect(jsonPath("$.tracks[0].topics[0].kind").value("SECTION"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children.length()").value(6))
        .andExpect(
            jsonPath("$.tracks[0].topics[0].children[0].key")
                .value("behavioral-interview-fundamentals"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[0].availability").value("COMING_SOON"))
        .andExpect(jsonPath("$.tracks[0].topics[1].key").value("non-star-questions"))
        .andExpect(jsonPath("$.tracks[0].topics[1].children.length()").value(12))
        .andExpect(jsonPath("$.tracks[0].topics[2].key").value("star-questions"))
        .andExpect(jsonPath("$.tracks[0].topics[2].children.length()").value(23))
        .andExpect(jsonPath("$.tracks[0].topics[2].children[22].key").value("ethical-ambiguity"));

    performContent(learner, "behavioral", "what-star-means").andExpect(status().isNotFound());
  }

  @Test
  void returnsTheGrantedCvOutlineAsComingSoon() throws Exception {
    AuthenticatedUser learner = createUser("cv", AppUserStatus.ACTIVE);
    grant(learner.id(), trackId("cv"), "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].key").value("cv"))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].topics[0].key").value("cv-foundations"))
        .andExpect(jsonPath("$.tracks[0].topics[0].kind").value("SECTION"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children.length()").value(7))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[0].key").value("cv-fundamentals"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[0].availability").value("COMING_SOON"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[6].key").value("final-review"));

    performContent(learner, "cv", "cv-fundamentals").andExpect(status().isNotFound());
  }

  @Test
  void returnsTheGrantedJobSearchOutlineAsComingSoon() throws Exception {
    AuthenticatedUser learner = createUser("job-search", AppUserStatus.ACTIVE);
    grant(learner.id(), trackId("job-search"), "ACTIVE");

    performList(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].key").value("job-search"))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(7))
        .andExpect(jsonPath("$.tracks[0].topics[0].key").value("define-your-target"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children.length()").value(3))
        .andExpect(
            jsonPath("$.tracks[0].topics[0].children[0].key").value("define-your-desired-role"))
        .andExpect(jsonPath("$.tracks[0].topics[0].children[0].availability").value("COMING_SOON"))
        .andExpect(jsonPath("$.tracks[0].topics[3].key").value("hiring-process"))
        .andExpect(jsonPath("$.tracks[0].topics[3].children.length()").value(7))
        .andExpect(jsonPath("$.tracks[0].topics[6].key").value("offers"))
        .andExpect(jsonPath("$.tracks[0].topics[6].children.length()").value(3))
        .andExpect(jsonPath("$.tracks[0].topics[6].children[2].key").value("negotiation"));

    performContent(learner, "job-search", "define-your-desired-role")
        .andExpect(status().isNotFound());
  }

  @Test
  void ignoresAnUnavailableGrantedTrack() throws Exception {
    AuthenticatedUser learner = createUser("unavailable", AppUserStatus.ACTIVE);
    UUID trackId =
        createTrack("unavailable-system-design", "Unavailable System Design", "COMING_SOON", 103);
    createTopic(trackId, "foundations", "Foundations", "ACTIVE", 1);
    grant(learner.id(), trackId, "ACTIVE");

    performList(learner).andExpect(status().isOk()).andExpect(jsonPath("$.tracks").isEmpty());
  }

  @Test
  void exposesTheLearnerTrackContractInLocalOpenApi() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['/api/v1/learn/tracks'].get.operationId").value("listLearnerTracks"))
        .andExpect(
            jsonPath("$.paths['/api/v1/learn/tracks'].get.security[0].sessionCookie").isArray())
        .andExpect(jsonPath("$.paths['/api/v1/learn/tracks'].get.responses['200']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/learn/tracks'].get.responses['401']").exists())
        .andExpect(jsonPath("$.components.schemas.TracksResponse").exists())
        .andExpect(jsonPath("$.components.schemas.TopicResponse.properties.kind").exists())
        .andExpect(jsonPath("$.components.schemas.TopicResponse.properties.availability").exists())
        .andExpect(
            jsonPath(
                "$.components.schemas.TopicResponse.properties.availability.enum",
                contains("ACTIVE", "COMING_SOON")))
        .andExpect(jsonPath("$.components.schemas.TopicResponse.properties.children").exists());
  }

  @Test
  void requiresAnActiveUserSessionForTopicContent() throws Exception {
    AuthenticatedUser suspended = createUser("suspended-content", AppUserStatus.SUSPENDED);

    mockMvc
        .perform(get("/api/v1/learn/tracks/algorithms/topics/arrays-and-lists"))
        .andExpect(status().isUnauthorized());
    performContent(suspended, "algorithms", "arrays-and-lists").andExpect(status().isForbidden());
  }

  @Test
  void returnsGrantedActiveTopicContent() throws Exception {
    AuthenticatedUser learner = createUser("content", AppUserStatus.ACTIVE);
    grant(learner.id(), trackId("algorithms"), "ACTIVE");

    performContent(learner, "algorithms", "arrays-and-lists")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.article.title").value("Arrays & Lists"))
        .andExpect(jsonPath("$.problems").isArray())
        .andExpect(jsonPath("$.quiz.title").value("Arrays & Lists knowledge check"));
  }

  @Test
  void returnsActiveTopicContentToAnAdministratorWithoutAGrant() throws Exception {
    AuthenticatedUser administrator = createUser("administrator-content", AppUserStatus.ACTIVE);
    makeAdministrator(administrator.id());

    performContent(administrator, "algorithms", "arrays-and-lists")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.article.title").value("Arrays & Lists"));
  }

  @Test
  void hidesTopicContentWithoutTheMatchingActiveGrant() throws Exception {
    AuthenticatedUser noGrant = createUser("content-no-grant", AppUserStatus.ACTIVE);
    AuthenticatedUser revoked = createUser("content-revoked", AppUserStatus.ACTIVE);
    AuthenticatedUser differentGrant = createUser("content-different", AppUserStatus.ACTIVE);
    UUID algorithmsTrackId = trackId("algorithms");
    UUID javaTrackId = createTrack("java-content", "Java Content", "ACTIVE", 20);
    grant(revoked.id(), algorithmsTrackId, "REVOKED");
    grant(differentGrant.id(), javaTrackId, "ACTIVE");

    performContent(noGrant, "algorithms", "arrays-and-lists").andExpect(status().isNotFound());
    performContent(revoked, "algorithms", "arrays-and-lists").andExpect(status().isNotFound());
    performContent(differentGrant, "algorithms", "arrays-and-lists")
        .andExpect(status().isNotFound());
  }

  @Test
  void hidesUnavailableOrMismatchedTopicContent() throws Exception {
    AuthenticatedUser learner = createUser("hidden-content", AppUserStatus.ACTIVE);
    UUID algorithmsTrackId = trackId("algorithms");
    grant(learner.id(), algorithmsTrackId, "ACTIVE");
    UUID otherTrackId = createTrack("other-content", "Other Content", "ACTIVE", 21);
    createTopic(otherTrackId, "arrays-and-lists-copy", "Arrays copy", "ACTIVE", 1);

    performContent(learner, "algorithms", "strings").andExpect(status().isNotFound());
    performContent(learner, "algorithms", "foundations").andExpect(status().isNotFound());
    performContent(learner, "other-content", "arrays-and-lists-copy")
        .andExpect(status().isNotFound());
    performContent(learner, "algorithms", "arrays-and-lists-copy").andExpect(status().isNotFound());
  }

  @Test
  void rejectsInvalidTopicContentKeys() throws Exception {
    AuthenticatedUser learner = createUser("invalid-content-key", AppUserStatus.ACTIVE);

    performContent(learner, "Algorithms", "arrays-and-lists").andExpect(status().isBadRequest());
  }

  @Test
  void exposesTheLearnerTopicContentContractInLocalOpenApi() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['/api/v1/learn/tracks/{trackKey}/topics/{topicKey}'].get.operationId")
                .value("getLearnerTopicContent"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/learn/tracks/{trackKey}/topics/{topicKey}'].get.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/learn/tracks/{trackKey}/topics/{topicKey}'].get.responses['404']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/learn/tracks/{trackKey}/topics/{topicKey}'].get.responses['401']")
                .exists());
  }

  private org.springframework.test.web.servlet.ResultActions performList(AuthenticatedUser user)
      throws Exception {
    return mockMvc.perform(
        get("/api/v1/learn/tracks").with(authentication(sessionAuthentication(user))));
  }

  private org.springframework.test.web.servlet.ResultActions performContent(
      AuthenticatedUser user, String trackKey, String topicKey) throws Exception {
    return mockMvc.perform(
        get("/api/v1/learn/tracks/{trackKey}/topics/{topicKey}", trackKey, topicKey)
            .with(authentication(sessionAuthentication(user))));
  }

  private AuthenticatedUser createUser(String key, AppUserStatus status) {
    UUID id =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values (?, ?, ?)
            returning id
            """,
            UUID.class,
            key + "-" + UUID.randomUUID() + "@example.com",
            "Learner " + key,
            status.name());
    return new AuthenticatedUser(id, status);
  }

  private UUID createTrack(String key, String title, String availability, int position) {
    return jdbcTemplate.queryForObject(
        """
        insert into track (key, title, availability, position)
        values (?, ?, ?, ?)
        returning id
        """,
        UUID.class,
        key,
        title,
        availability,
        position);
  }

  private void createTopic(
      UUID trackId, String key, String title, String availability, int position) {
    jdbcTemplate.update(
        """
        insert into topic (
          track_id, key, title, description, availability, position,
          kind, resource_path, resource_sha256
        ) values (?, ?, ?, ?, ?, ?, 'MATERIAL', ?, ?)
        """,
        trackId,
        key,
        title,
        title + " summary",
        availability,
        position,
        "curriculum/test/" + key + "/material.yaml",
        "a".repeat(64));
  }

  private UUID trackId(String key) {
    return jdbcTemplate.queryForObject("select id from track where key = ?", UUID.class, key);
  }

  private void grant(UUID userId, UUID trackId, String status) {
    Instant grantedAt = Instant.parse("2026-09-04T12:00:00Z");
    jdbcTemplate.update(
        """
        insert into track_grant (
          user_id, track_id, status, granted_by, granted_at, revoked_at
        ) values (?, ?, ?, ?, ?, ?)
        """,
        userId,
        trackId,
        status,
        userId,
        Timestamp.from(grantedAt),
        "REVOKED".equals(status) ? Timestamp.from(grantedAt.plusSeconds(60)) : null);
  }

  private void makeAdministrator(UUID userId) {
    jdbcTemplate.update("insert into user_role (user_id, role) values (?, 'ADMIN')", userId);
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
