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
@Table(name = "roadmap_template_terminal_edge")
@IdClass(RoadmapTemplateTerminalEdgeId.class)
public class RoadmapTemplateTerminalEdgeEntity {

  @Id
  @Column(name = "template_id", nullable = false)
  private UUID templateId;

  @Id
  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private RoadmapTerminal terminal;

  @Id
  @Column(name = "track_id", nullable = false)
  private UUID trackId;

  protected RoadmapTemplateTerminalEdgeEntity() {}

  public static RoadmapTemplateTerminalEdgeEntity create(
      UUID templateId, RoadmapTerminal terminal, UUID trackId) {
    RoadmapTemplateTerminalEdgeEntity edge = new RoadmapTemplateTerminalEdgeEntity();
    edge.templateId = templateId;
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
