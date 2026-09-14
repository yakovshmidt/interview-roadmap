package com.interviewroadmap.progress.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("local")
class LearnerTopicProgressApplicationTest {

  private static final String TRACK_KEY = "algorithms";
  private static final String TOPIC_KEY = "arrays-and-lists";

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Autowired
  LearnerTopicProgressApplicationTest(
      JdbcTemplate jdbcTemplate, WebApplicationContext applicationContext) {
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void storesListsAndRemovesOnlyTheCurrentLearnersAuthoredCheckpoints() throws Exception {
    AuthenticatedUser learner = createUser("progress-owner", AppUserStatus.ACTIVE);
    AuthenticatedUser otherLearner = createUser("progress-other", AppUserStatus.ACTIVE);
    grant(learner.id());
    grant(otherLearner.id());

    getProgress(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedCheckpointKeys").isEmpty());

    complete(learner, "material-array-list").andExpect(status().isNoContent());
    complete(learner, "problem-plus-one").andExpect(status().isNoContent());
    complete(learner, "problem-plus-one").andExpect(status().isNoContent());
    insertRemovedCheckpoint(learner.id());

    getProgress(learner)
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.completedCheckpointKeys",
                containsInAnyOrder("material-array-list", "problem-plus-one")))
        .andExpect(jsonPath("$.completedCheckpointKeys.length()").value(2))
        .andExpect(jsonPath("$.requiredCheckpointKeys").isNotEmpty());
    getProgress(otherLearner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedCheckpointKeys").isEmpty());

    uncomplete(learner, "problem-plus-one").andExpect(status().isNoContent());
    uncomplete(learner, "problem-plus-one").andExpect(status().isNoContent());
    getProgress(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedCheckpointKeys[0]").value("material-array-list"))
        .andExpect(jsonPath("$.completedCheckpointKeys.length()").value(1));
  }

  @Test
  void completesAndUncompletesAllRequiredCheckpointsAtomically() throws Exception {
    AuthenticatedUser learner = createUser("progress-topic", AppUserStatus.ACTIVE);
    grant(learner.id());

    completeTopic(learner).andExpect(status().isNoContent());
    JsonNode completedProgress =
        objectMapper.readTree(
            getProgress(learner)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    assertThat(stringValues(completedProgress.get("completedCheckpointKeys")))
        .containsExactlyInAnyOrderElementsOf(
            stringValues(completedProgress.get("requiredCheckpointKeys")));

    uncompleteTopic(learner).andExpect(status().isNoContent());
    getProgress(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedCheckpointKeys").isEmpty());
  }

  @Test
  void summarizesCompletedPublishedTopicsAcrossAccessibleTracks() throws Exception {
    AuthenticatedUser learner = createUser("progress-summary", AppUserStatus.ACTIVE);
    grant(learner.id());

    getSummary(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedTopics").value(0))
        .andExpect(jsonPath("$.totalTopics").value(14))
        .andExpect(jsonPath("$.tracks.length()").value(1))
        .andExpect(jsonPath("$.tracks[0].trackKey").value("algorithms"))
        .andExpect(jsonPath("$.tracks[0].completedTopics").value(0))
        .andExpect(jsonPath("$.tracks[0].totalTopics").value(14))
        .andExpect(jsonPath("$.tracks[0].topics.length()").value(14))
        .andExpect(
            jsonPath("$.tracks[0].topics[?(@.topicKey == 'arrays-and-lists')].state")
                .value(hasItem("NOT_STARTED")));

    insertRemovedCheckpoint(learner.id());
    getSummary(learner)
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.tracks[0].topics[?(@.topicKey == 'arrays-and-lists')].state")
                .value(hasItem("NOT_STARTED")));

    complete(learner, "material-array-list").andExpect(status().isNoContent());
    getSummary(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedTopics").value(0))
        .andExpect(
            jsonPath("$.tracks[0].topics[?(@.topicKey == 'arrays-and-lists')].state")
                .value(hasItem("IN_PROGRESS")));

    completeTopic(learner).andExpect(status().isNoContent());

    getSummary(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedTopics").value(1))
        .andExpect(jsonPath("$.totalTopics").value(14))
        .andExpect(jsonPath("$.tracks[0].completedTopics").value(1))
        .andExpect(
            jsonPath("$.tracks[0].topics[?(@.topicKey == 'arrays-and-lists')].state")
                .value(hasItem("COMPLETED")));
  }

  @Test
  void omitsUngrantedTracksAndIncludesEveryActiveTrackForAdministrators() throws Exception {
    AuthenticatedUser learner = createUser("progress-summary-no-grant", AppUserStatus.ACTIVE);
    AuthenticatedUser administrator = createUser("progress-summary-admin", AppUserStatus.ACTIVE);
    makeAdministrator(administrator.id());

    getSummary(learner)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedTopics").value(0))
        .andExpect(jsonPath("$.totalTopics").value(0))
        .andExpect(jsonPath("$.tracks").isEmpty());

    getSummary(administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedTopics").value(0))
        .andExpect(jsonPath("$.totalTopics").value(14))
        .andExpect(jsonPath("$.tracks.length()").value(5))
        .andExpect(jsonPath("$.tracks[0].trackKey").value("algorithms"))
        .andExpect(jsonPath("$.tracks[0].totalTopics").value(14))
        .andExpect(jsonPath("$.tracks[1].totalTopics").value(0))
        .andExpect(jsonPath("$.tracks[2].totalTopics").value(0))
        .andExpect(jsonPath("$.tracks[3].totalTopics").value(0))
        .andExpect(jsonPath("$.tracks[4].trackKey").value("job-search"))
        .andExpect(jsonPath("$.tracks[4].totalTopics").value(0));
  }

  @Test
  void hidesProgressWithoutTopicAccessAndAcceptsAnAdministratorWithoutAGrant() throws Exception {
    AuthenticatedUser learner = createUser("progress-no-grant", AppUserStatus.ACTIVE);
    AuthenticatedUser administrator = createUser("progress-admin", AppUserStatus.ACTIVE);
    makeAdministrator(administrator.id());

    getProgress(learner).andExpect(status().isNotFound());
    complete(learner, "problem-plus-one").andExpect(status().isNotFound());
    getProgress(administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedCheckpointKeys").isEmpty());

    assertThat(completionCount(learner.id())).isZero();
  }

  @Test
  void rejectsAKeyThatIsNotInTheCurrentTopicContent() throws Exception {
    AuthenticatedUser learner = createUser("progress-invalid", AppUserStatus.ACTIVE);
    grant(learner.id());

    complete(learner, "problem-two-sum")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("TOPIC_PROGRESS_NOT_FOUND"));
    complete(learner, "quiz-arrays-and-lists")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("TOPIC_PROGRESS_NOT_FOUND"));
    assertThat(completionCount(learner.id())).isZero();
  }

  @Test
  void rejectsInvalidTrackOrTopicKeys() throws Exception {
    AuthenticatedUser learner = createUser("progress-invalid-path", AppUserStatus.ACTIVE);

    mockMvc
        .perform(
            get(progressPath(), "Algorithms", TOPIC_KEY)
                .with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_TOPIC_LOOKUP"));
  }

  @Test
  void requiresAuthenticationAnActiveAccountAndCsrfForMutations() throws Exception {
    AuthenticatedUser suspended = createUser("progress-suspended", AppUserStatus.SUSPENDED);
    grant(suspended.id());

    mockMvc.perform(get(progressPath(), TRACK_KEY, TOPIC_KEY)).andExpect(status().isUnauthorized());
    mockMvc.perform(get(summaryPath())).andExpect(status().isUnauthorized());
    getProgress(suspended).andExpect(status().isForbidden());
    getSummary(suspended).andExpect(status().isForbidden());
    mockMvc
        .perform(
            put(checkpointPath(), TRACK_KEY, TOPIC_KEY, "problem-plus-one")
                .with(authentication(sessionAuthentication(suspended))))
        .andExpect(status().isForbidden());

    AuthenticatedUser learner = createUser("progress-csrf", AppUserStatus.ACTIVE);
    grant(learner.id());
    mockMvc
        .perform(
            put(checkpointPath(), TRACK_KEY, TOPIC_KEY, "problem-plus-one")
                .with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            put(progressPath() + "/completion", TRACK_KEY, TOPIC_KEY)
                .with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());
    assertThat(completionCount(learner.id())).isZero();

    complete(learner, "problem-plus-one").andExpect(status().isNoContent());
    mockMvc
        .perform(
            delete(checkpointPath(), TRACK_KEY, TOPIC_KEY, "problem-plus-one")
                .with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());
    assertThat(completionCount(learner.id())).isOne();
  }

  @Test
  void exposesTheProgressContractInLocalOpenApi() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['%s'].get.operationId".formatted(progressPath()))
                .value("getTopicProgress"))
        .andExpect(
            jsonPath("$.paths['%s'].get.operationId".formatted(summaryPath()))
                .value("getLearnerProgressSummary"))
        .andExpect(
            jsonPath("$.paths['%s'].put.operationId".formatted(checkpointPath()))
                .value("completeTopicCheckpoint"))
        .andExpect(
            jsonPath("$.paths['%s'].delete.operationId".formatted(checkpointPath()))
                .value("uncompleteTopicCheckpoint"))
        .andExpect(
            jsonPath("$.paths['%s'].put.operationId".formatted(completionPath()))
                .value("completeTopic"))
        .andExpect(
            jsonPath("$.paths['%s'].delete.operationId".formatted(completionPath()))
                .value("uncompleteTopic"))
        .andExpect(
            jsonPath("$.paths['%s'].put.responses['409']".formatted(completionPath())).exists())
        .andExpect(
            jsonPath("$.paths['%s'].delete.responses['409']".formatted(completionPath())).exists())
        .andExpect(
            jsonPath("$.paths['%s'].put.security[0].sessionCookie".formatted(completionPath()))
                .isArray())
        .andExpect(
            jsonPath("$.paths['%s'].put.security[0].csrfToken".formatted(completionPath()))
                .isArray())
        .andExpect(
            jsonPath("$.paths['%s'].put.security[0].sessionCookie".formatted(checkpointPath()))
                .isArray())
        .andExpect(
            jsonPath("$.paths['%s'].put.security[0].csrfToken".formatted(checkpointPath()))
                .isArray())
        .andExpect(
            jsonPath("$.paths['%s'].put.responses['409']".formatted(checkpointPath())).exists())
        .andExpect(jsonPath("$.components.schemas.TopicProgressResponse").exists())
        .andExpect(jsonPath("$.components.schemas.ProgressSummaryResponse").exists());
  }

  private ResultActions getSummary(AuthenticatedUser user) throws Exception {
    return mockMvc.perform(get(summaryPath()).with(authentication(sessionAuthentication(user))));
  }

  private ResultActions getProgress(AuthenticatedUser user) throws Exception {
    return mockMvc.perform(
        get(progressPath(), TRACK_KEY, TOPIC_KEY)
            .with(authentication(sessionAuthentication(user))));
  }

  private ResultActions complete(AuthenticatedUser user, String checkpointKey) throws Exception {
    return mockMvc.perform(
        put(checkpointPath(), TRACK_KEY, TOPIC_KEY, checkpointKey)
            .with(authentication(sessionAuthentication(user)))
            .with(csrf()));
  }

  private ResultActions uncomplete(AuthenticatedUser user, String checkpointKey) throws Exception {
    return mockMvc.perform(
        delete(checkpointPath(), TRACK_KEY, TOPIC_KEY, checkpointKey)
            .with(authentication(sessionAuthentication(user)))
            .with(csrf()));
  }

  private ResultActions completeTopic(AuthenticatedUser user) throws Exception {
    return mockMvc.perform(
        put(progressPath() + "/completion", TRACK_KEY, TOPIC_KEY)
            .with(authentication(sessionAuthentication(user)))
            .with(csrf()));
  }

  private ResultActions uncompleteTopic(AuthenticatedUser user) throws Exception {
    return mockMvc.perform(
        delete(progressPath() + "/completion", TRACK_KEY, TOPIC_KEY)
            .with(authentication(sessionAuthentication(user)))
            .with(csrf()));
  }

  private List<String> stringValues(JsonNode array) {
    return java.util.stream.StreamSupport.stream(array.spliterator(), false)
        .map(JsonNode::asText)
        .toList();
  }

  private String progressPath() {
    return "/api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress";
  }

  private String summaryPath() {
    return "/api/v1/learn/progress";
  }

  private String checkpointPath() {
    return progressPath() + "/checkpoints/{checkpointKey}";
  }

  private String completionPath() {
    return progressPath() + "/completion";
  }

  private AuthenticatedUser createUser(String key, AppUserStatus status) {
    UUID userId = UUID.randomUUID();
    jdbcTemplate.update(
        "insert into app_user (id, email, display_name, status) values (?, ?, ?, ?)",
        userId,
        key + "@example.com",
        key,
        status.name());
    return new AuthenticatedUser(userId, status);
  }

  private void grant(UUID userId) {
    Instant grantedAt = Instant.parse("2026-09-05T12:00:00Z");
    UUID trackId = trackId();
    jdbcTemplate.update(
        """
        insert into track_grant (user_id, track_id, status, granted_by, granted_at)
        values (?, ?, 'ACTIVE', ?, ?)
        """,
        userId,
        trackId,
        userId,
        Timestamp.from(grantedAt));
  }

  private void makeAdministrator(UUID userId) {
    jdbcTemplate.update("insert into user_role (user_id, role) values (?, 'ADMIN')", userId);
  }

  private int completionCount(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select count(*) from topic_checkpoint_completion where user_id = ?",
        Integer.class,
        userId);
  }

  private void insertRemovedCheckpoint(UUID userId) {
    jdbcTemplate.update(
        """
        insert into topic_checkpoint_completion (user_id, topic_id, checkpoint_key, completed_at)
        values (?, (select id from topic where key = ?), 'removed-checkpoint', now())
        """,
        userId,
        TOPIC_KEY);
  }

  private UUID trackId() {
    return jdbcTemplate.queryForObject("select id from track where key = 'algorithms'", UUID.class);
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
