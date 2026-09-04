package com.interviewroadmap.catalog.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "track")
public class TrackEntity {

  @Id private UUID id;

  @Column(name = "key", nullable = false)
  private String key;

  @Column(nullable = false)
  private String title;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TrackAvailability availability;

  @Column(nullable = false)
  private int position;

  protected TrackEntity() {}

  public UUID id() {
    return id;
  }

  public String key() {
    return key;
  }

  public String title() {
    return title;
  }

  public TrackReference reference() {
    return new TrackReference(id, key, title);
  }
}
