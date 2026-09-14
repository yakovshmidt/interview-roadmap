package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.UUID;

@Entity
@IdClass(UserRoadmapNodePositionEntity.Key.class)
@Table(name = "user_roadmap_node_position")
public class UserRoadmapNodePositionEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Id
  @Column(name = "track_id", nullable = false)
  private UUID trackId;

  @Column(nullable = false)
  private int x;

  @Column(nullable = false)
  private int y;

  protected UserRoadmapNodePositionEntity() {}

  public static UserRoadmapNodePositionEntity create(UUID userId, UUID trackId, int x, int y) {
    UserRoadmapNodePositionEntity position = new UserRoadmapNodePositionEntity();
    position.userId = userId;
    position.trackId = trackId;
    position.x = x;
    position.y = y;
    return position;
  }

  public UUID trackId() {
    return trackId;
  }

  public int x() {
    return x;
  }

  public int y() {
    return y;
  }

  public record Key(UUID userId, UUID trackId) implements Serializable {}
}
