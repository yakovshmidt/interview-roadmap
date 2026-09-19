package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "roadmap_template")
public class RoadmapTemplateEntity {

  @Id private UUID id;

  @Column(nullable = false, unique = true, length = 120)
  private String name;

  @Column(nullable = false, length = 500)
  private String description;

  @Column(nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected RoadmapTemplateEntity() {}

  public static RoadmapTemplateEntity create(
      UUID id, String name, String description, Instant now) {
    RoadmapTemplateEntity template = new RoadmapTemplateEntity();
    template.id = id;
    template.name = name;
    template.description = description;
    template.createdAt = now;
    template.updatedAt = now;
    return template;
  }

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public String description() {
    return description;
  }

  public long version() {
    return version;
  }

  public void update(String updatedName, String updatedDescription, Instant now) {
    name = updatedName;
    description = updatedDescription;
    version++;
    updatedAt = now;
  }
}
