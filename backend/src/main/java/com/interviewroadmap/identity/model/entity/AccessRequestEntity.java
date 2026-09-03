package com.interviewroadmap.identity.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "access_request")
public class AccessRequestEntity {

  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUserEntity user;

  @Column(name = "user_id", insertable = false, updatable = false)
  private UUID userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AccessRequestStatus status;

  @CreationTimestamp
  @Column(name = "requested_at", nullable = false)
  private Instant requestedAt;

  @Nullable
  @Column(name = "resolved_at")
  private Instant resolvedAt;

  @Nullable
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "resolved_by")
  private AppUserEntity resolvedBy;

  @Nullable
  @Column(name = "decision_note")
  private String decisionNote;

  protected AccessRequestEntity() {}

  public static AccessRequestEntity pending(AppUserEntity user) {
    AccessRequestEntity request = new AccessRequestEntity();
    request.user = user;
    request.status = AccessRequestStatus.PENDING;
    return request;
  }

  public UUID persistedId() {
    return Objects.requireNonNull(id, "request must be persisted before its ID is read");
  }

  public UUID persistedUserId() {
    return Objects.requireNonNull(userId, "request must be persisted before its user ID is read");
  }

  public AppUserEntity user() {
    return user;
  }

  public AccessRequestStatus status() {
    return status;
  }

  public Instant requestedAt() {
    return requestedAt;
  }

  public void approve(AppUserEntity administrator, Instant resolvedAt) {
    resolve(AccessRequestStatus.APPROVED, administrator, resolvedAt);
  }

  public void reject(AppUserEntity administrator, Instant resolvedAt) {
    resolve(AccessRequestStatus.REJECTED, administrator, resolvedAt);
  }

  private void resolve(
      AccessRequestStatus decision, AppUserEntity administrator, Instant resolvedAt) {
    if (status != AccessRequestStatus.PENDING) {
      throw new IllegalStateException("Only a pending access request can be resolved");
    }
    status = decision;
    this.resolvedAt = resolvedAt;
    resolvedBy = administrator;
  }
}
