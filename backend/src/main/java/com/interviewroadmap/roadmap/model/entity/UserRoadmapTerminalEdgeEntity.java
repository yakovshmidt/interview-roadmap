package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "user_roadmap_terminal_edge")
@IdClass(UserRoadmapTerminalEdgeId.class)
public class UserRoadmapTerminalEdgeEntity {
  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Id
  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private RoadmapTerminal terminal;

  @Id
  @Column(name = "track_id", nullable = false)
  private UUID trackId;

  protected UserRoadmapTerminalEdgeEntity() {}

  public static UserRoadmapTerminalEdgeEntity create(
      UUID userId, RoadmapTerminal terminal, UUID trackId) {
    UserRoadmapTerminalEdgeEntity edge = new UserRoadmapTerminalEdgeEntity();
    edge.userId = userId;
    edge.terminal = terminal;
    edge.trackId = trackId;
    return edge;
  }

  public RoadmapTerminal terminal() {
    return terminal;
  }

  public UUID trackId() {
    return trackId;
  }
}
