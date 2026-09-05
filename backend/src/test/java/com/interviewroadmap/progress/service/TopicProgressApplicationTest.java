package com.interviewroadmap.progress.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("local")
class TopicProgressApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final TopicProgressService progressService;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  TopicProgressApplicationTest(TopicProgressService progressService, JdbcTemplate jdbcTemplate) {
    this.progressService = progressService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void storesCompletedCheckpointOnceAndListsItForTheUserAndTopic() {
    UUID userId = createUser("progress-complete@example.com");
    UUID topicId = topicId("arrays-and-lists");

    progressService.markCompleted(userId, topicId, "problem-plus-one");
    progressService.markCompleted(userId, topicId, "problem-plus-one");

    assertThat(progressService.listCompletedCheckpointKeys(userId, topicId))
        .containsExactly("problem-plus-one");
    assertThat(completionCount(userId, topicId, "problem-plus-one")).isOne();
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select completed_at is not null
                from topic_checkpoint_completion
                where user_id = ? and topic_id = ? and checkpoint_key = ?
                """,
                Boolean.class,
                userId,
                topicId,
                "problem-plus-one"))
        .isTrue();
  }

  @Test
  void removesCompletedCheckpointIdempotently() {
    UUID userId = createUser("progress-incomplete@example.com");
    UUID topicId = topicId("arrays-and-lists");
    progressService.markCompleted(userId, topicId, "quiz-array-access");

    progressService.markIncomplete(userId, topicId, "quiz-array-access");
    progressService.markIncomplete(userId, topicId, "quiz-array-access");

    assertThat(progressService.listCompletedCheckpointKeys(userId, topicId)).isEmpty();
  }

  @Test
  void rejectsCheckpointKeysThatCannotIdentifyAuthoredContent() {
    UUID userId = createUser("progress-invalid@example.com");
    UUID topicId = topicId("arrays-and-lists");

    assertThatThrownBy(() -> progressService.markCompleted(userId, topicId, "Not A Key"))
        .isInstanceOf(InvalidTopicCheckpointKeyException.class);
    assertThatThrownBy(() -> progressService.markCompleted(userId, topicId, null))
        .isInstanceOf(InvalidTopicCheckpointKeyException.class);
    assertThat(progressService.listCompletedCheckpointKeys(userId, topicId)).isEmpty();
  }

  @Test
  void isolatesProgressByUserAndTopic() {
    UUID firstUserId = createUser("progress-first@example.com");
    UUID secondUserId = createUser("progress-second@example.com");
    UUID arraysTopicId = topicId("arrays-and-lists");
    UUID mapsTopicId = topicId("map");

    progressService.markCompleted(firstUserId, arraysTopicId, "material-array-list");
    progressService.markCompleted(secondUserId, arraysTopicId, "material-array-list");
    progressService.markCompleted(firstUserId, mapsTopicId, "material-map");

    assertThat(progressService.listCompletedCheckpointKeys(firstUserId, arraysTopicId))
        .containsExactly("material-array-list");
    assertThat(progressService.listCompletedCheckpointKeys(secondUserId, arraysTopicId))
        .containsExactly("material-array-list");
    assertThat(progressService.listCompletedCheckpointKeys(firstUserId, mapsTopicId))
        .containsExactly("material-map");
  }

  private UUID createUser(String email) {
    UUID userId = UUID.randomUUID();
    jdbcTemplate.update(
        """
        insert into app_user (id, email, display_name, status)
        values (?, ?, 'Progress learner', 'ACTIVE')
        """,
        userId,
        email);
    return userId;
  }

  private UUID topicId(String topicKey) {
    return jdbcTemplate.queryForObject("select id from topic where key = ?", UUID.class, topicKey);
  }

  private int completionCount(UUID userId, UUID topicId, String checkpointKey) {
    return jdbcTemplate.queryForObject(
        """
        select count(*)
        from topic_checkpoint_completion
        where user_id = ? and topic_id = ? and checkpoint_key = ?
        """,
        Integer.class,
        userId,
        topicId,
        checkpointKey);
  }
}
