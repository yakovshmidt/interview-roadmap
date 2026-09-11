package com.interviewroadmap.progress.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "topic_checkpoint_completion")
@IdClass(TopicCheckpointCompletionId.class)
public class TopicCheckpointCompletionEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Id
  @Column(name = "topic_id", nullable = false)
  private UUID topicId;

  @Id
  @Column(name = "checkpoint_key", nullable = false, length = 200)
  private String checkpointKey;

  @Column(name = "completed_at", nullable = false)
  private Instant completedAt;

  protected TopicCheckpointCompletionEntity() {}

  public static TopicCheckpointCompletionEntity completed(
      UUID userId, UUID topicId, String checkpointKey, Instant completedAt) {
    TopicCheckpointCompletionEntity completion = new TopicCheckpointCompletionEntity();
    completion.userId = userId;
    completion.topicId = topicId;
    completion.checkpointKey = checkpointKey;
    completion.completedAt = completedAt;
    return completion;
  }

  public String checkpointKey() {
    return checkpointKey;
  }

  public UUID topicId() {
    return topicId;
  }

  public Instant completedAt() {
    return completedAt;
  }
}
