package com.interviewroadmap.identity.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "track_grant")
@IdClass(TrackGrantId.class)
public class TrackGrantEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Id
  @Column(name = "track_id", nullable = false)
  private UUID trackId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TrackGrantStatus status;

  @Column(name = "granted_by", nullable = false)
  private UUID grantedBy;

  @Column(name = "granted_at", nullable = false)
  private Instant grantedAt;

  @Nullable
  @Column(name = "revoked_at")
  private Instant revokedAt;

  protected TrackGrantEntity() {}

  public static TrackGrantEntity manual(
      UUID userId, UUID trackId, UUID administratorId, Instant grantedAt) {
    TrackGrantEntity grant = new TrackGrantEntity();
    grant.userId = userId;
    grant.trackId = trackId;
    grant.status = TrackGrantStatus.ACTIVE;
    grant.grantedBy = administratorId;
    grant.grantedAt = grantedAt;
    return grant;
  }

  public TrackGrantStatus status() {
    return status;
  }

  public UUID trackId() {
    return trackId;
  }

  public void reactivate(UUID administratorId, Instant now) {
    status = TrackGrantStatus.ACTIVE;
    grantedBy = administratorId;
    grantedAt = now;
    revokedAt = null;
  }

  public void revoke(Instant now) {
    status = TrackGrantStatus.REVOKED;
    revokedAt = now;
  }
}
