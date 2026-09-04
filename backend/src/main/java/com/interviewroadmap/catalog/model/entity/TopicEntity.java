package com.interviewroadmap.catalog.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "topic")
public class TopicEntity {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "track_id", nullable = false)
  private TrackEntity track;

  @Column(name = "key", nullable = false)
  private String key;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TrackAvailability availability;

  @Column(nullable = false)
  private int position;

  @Column(name = "resource_path", nullable = false)
  private String contentReference;

  @Column(name = "resource_sha256", nullable = false)
  private String contentSha256;

  protected TopicEntity() {}

  public UUID trackId() {
    return track.id();
  }

  public String key() {
    return key;
  }

  public String title() {
    return title;
  }

  public String description() {
    return description;
  }

  public int position() {
    return position;
  }

  public TopicContentReference contentReference() {
    return new TopicContentReference(track.key(), key, contentReference, contentSha256);
  }
}
