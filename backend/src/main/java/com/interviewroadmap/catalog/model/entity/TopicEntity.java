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
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "topic")
public class TopicEntity {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "track_id", nullable = false)
  private TrackEntity track;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_topic_id")
  private @Nullable TopicEntity parent;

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

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TopicKind kind;

  @Column(name = "resource_path")
  private @Nullable String contentReference;

  @Column(name = "resource_sha256")
  private @Nullable String contentSha256;

  protected TopicEntity() {}

  public UUID trackId() {
    return track.id();
  }

  public UUID id() {
    return id;
  }

  public @Nullable UUID parentId() {
    return parent == null ? null : parent.id();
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

  public TopicKind kind() {
    return kind;
  }

  public TrackAvailability availability() {
    return availability;
  }

  public TopicContentReference contentReference() {
    return new TopicContentReference(
        track.key(),
        key,
        Objects.requireNonNull(contentReference, "Material resource path is required"),
        Objects.requireNonNull(contentSha256, "Material resource checksum is required"));
  }
}
