package com.interviewroadmap.releases.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "content_release")
public class ContentReleaseEntity {

  @Id private UUID id;

  @Column(name = "track_id", nullable = false)
  private UUID trackId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ContentReleaseStatus status;

  protected ContentReleaseEntity() {}

  public UUID trackId() {
    return trackId;
  }
}
