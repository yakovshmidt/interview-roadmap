package com.interviewroadmap.catalog.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "learning_track")
public class LearningTrackEntity {

  @Id private UUID id;

  @Column(name = "key", nullable = false)
  private String key;

  protected LearningTrackEntity() {}
}
