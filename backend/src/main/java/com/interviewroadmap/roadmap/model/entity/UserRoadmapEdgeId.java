package com.interviewroadmap.roadmap.model.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class UserRoadmapEdgeId implements Serializable {

  private UUID userId;
  private UUID predecessorTrackId;
  private UUID successorTrackId;

  protected UserRoadmapEdgeId() {}

  public UserRoadmapEdgeId(UUID userId, UUID predecessorTrackId, UUID successorTrackId) {
    this.userId = userId;
    this.predecessorTrackId = predecessorTrackId;
    this.successorTrackId = successorTrackId;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof UserRoadmapEdgeId that)) {
      return false;
    }
    return Objects.equals(userId, that.userId)
        && Objects.equals(predecessorTrackId, that.predecessorTrackId)
        && Objects.equals(successorTrackId, that.successorTrackId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(userId, predecessorTrackId, successorTrackId);
  }
}
