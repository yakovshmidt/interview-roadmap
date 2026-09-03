package com.interviewroadmap.releases.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "release_assignment")
public class ReleaseAssignmentEntity {

  @Id @GeneratedValue private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "release_id", nullable = false)
  private UUID releaseId;

  @Column(name = "available_from", nullable = false)
  private Instant availableFrom;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ReleaseAssignmentStatus status;

  @Column(name = "assigned_by", nullable = false)
  private UUID assignedBy;

  @Column(name = "assigned_at", nullable = false)
  private Instant assignedAt;

  @Nullable
  @Column(name = "revoked_at")
  private Instant revokedAt;

  protected ReleaseAssignmentEntity() {}

  public static ReleaseAssignmentEntity active(
      UUID userId,
      UUID releaseId,
      Instant availableFrom,
      UUID administratorId,
      Instant assignedAt) {
    ReleaseAssignmentEntity assignment = new ReleaseAssignmentEntity();
    assignment.userId = userId;
    assignment.releaseId = releaseId;
    assignment.availableFrom = availableFrom;
    assignment.status = ReleaseAssignmentStatus.ACTIVE;
    assignment.assignedBy = administratorId;
    assignment.assignedAt = assignedAt;
    return assignment;
  }

  public ReleaseAssignmentStatus status() {
    return status;
  }
}
