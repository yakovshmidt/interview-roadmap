package com.interviewroadmap.catalog.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "learning_track")
public class LearningTrackEntity {

  @Id private UUID id;

  @Column(name = "key", nullable = false)
  private String key;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TrackAvailability availability;

  protected LearningTrackEntity() {}

  public LearningTrackReference reference() {
    return new LearningTrackReference(id, key);
  }
}
