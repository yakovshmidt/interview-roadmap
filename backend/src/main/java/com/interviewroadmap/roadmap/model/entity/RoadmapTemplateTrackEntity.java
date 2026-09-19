package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "roadmap_template_track")
@IdClass(RoadmapTemplateTrackId.class)
public class RoadmapTemplateTrackEntity {

  @Id
  @Column(name = "template_id", nullable = false)
  private UUID templateId;

  @Id
  @Column(name = "track_id", nullable = false)
  private UUID trackId;

  @Column(nullable = false)
  private int x;

  @Column(nullable = false)
  private int y;

  protected RoadmapTemplateTrackEntity() {}

  public static RoadmapTemplateTrackEntity create(UUID templateId, UUID trackId, int x, int y) {
    RoadmapTemplateTrackEntity node = new RoadmapTemplateTrackEntity();
    node.templateId = templateId;
    node.trackId = trackId;
    node.x = x;
    node.y = y;
    return node;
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
}
