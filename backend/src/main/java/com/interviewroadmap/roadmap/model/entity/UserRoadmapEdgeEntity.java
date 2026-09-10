package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "user_roadmap_edge")
@IdClass(UserRoadmapEdgeId.class)
public class UserRoadmapEdgeEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Id
  @Column(name = "predecessor_track_id", nullable = false)
  private UUID predecessorTrackId;

  @Id
  @Column(name = "successor_track_id", nullable = false)
  private UUID successorTrackId;

  protected UserRoadmapEdgeEntity() {}

  public static UserRoadmapEdgeEntity create(
      UUID userId, UUID predecessorTrackId, UUID successorTrackId) {
    UserRoadmapEdgeEntity edge = new UserRoadmapEdgeEntity();
    edge.userId = userId;
    edge.predecessorTrackId = predecessorTrackId;
    edge.successorTrackId = successorTrackId;
    return edge;
  }

  public UUID predecessorTrackId() {
    return predecessorTrackId;
  }

  public UUID successorTrackId() {
    return successorTrackId;
  }
}
