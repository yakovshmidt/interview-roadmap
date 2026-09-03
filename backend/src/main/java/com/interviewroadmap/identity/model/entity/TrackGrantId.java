package com.interviewroadmap.identity.model.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class TrackGrantId implements Serializable {

  private UUID userId;
  private UUID trackId;

  protected TrackGrantId() {}

  public TrackGrantId(UUID userId, UUID trackId) {
    this.userId = userId;
    this.trackId = trackId;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof TrackGrantId that)) {
      return false;
    }
    return Objects.equals(userId, that.userId) && Objects.equals(trackId, that.trackId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(userId, trackId);
  }
}
