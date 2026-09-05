package com.interviewroadmap.progress.model.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class TopicCheckpointCompletionId implements Serializable {

  private UUID userId;
  private UUID topicId;
  private String checkpointKey;

  protected TopicCheckpointCompletionId() {}

  public TopicCheckpointCompletionId(UUID userId, UUID topicId, String checkpointKey) {
    this.userId = userId;
    this.topicId = topicId;
    this.checkpointKey = checkpointKey;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof TopicCheckpointCompletionId that)) {
      return false;
    }
    return Objects.equals(userId, that.userId)
        && Objects.equals(topicId, that.topicId)
        && Objects.equals(checkpointKey, that.checkpointKey);
  }

  @Override
  public int hashCode() {
    return Objects.hash(userId, topicId, checkpointKey);
  }
}
