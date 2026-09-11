package com.interviewroadmap.roadmap.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "user_roadmap")
public class UserRoadmapEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(nullable = false)
  private long version;

  protected UserRoadmapEntity() {}

  public static UserRoadmapEntity create(UUID userId) {
    UserRoadmapEntity roadmap = new UserRoadmapEntity();
    roadmap.userId = userId;
    return roadmap;
  }

  public long version() {
    return version;
  }
}
