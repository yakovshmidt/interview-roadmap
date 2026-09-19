package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "roadmap_template_edge")
@IdClass(RoadmapTemplateEdgeId.class)
public class RoadmapTemplateEdgeEntity {

  @Id
  @Column(name = "template_id", nullable = false)
  private UUID templateId;

  @Id
  @Column(name = "predecessor_track_id", nullable = false)
  private UUID predecessorTrackId;

  @Id
  @Column(name = "successor_track_id", nullable = false)
  private UUID successorTrackId;

  protected RoadmapTemplateEdgeEntity() {}

  public static RoadmapTemplateEdgeEntity create(
      UUID templateId, UUID predecessorTrackId, UUID successorTrackId) {
    RoadmapTemplateEdgeEntity edge = new RoadmapTemplateEdgeEntity();
    edge.templateId = templateId;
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
