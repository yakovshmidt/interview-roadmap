package com.interviewroadmap.identity.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "app_user")
public class AppUserEntity {

  @Id @GeneratedValue private UUID id;

  @Version
  @Column(nullable = false)
  private long version;

  @Column(nullable = false)
  private String email;

  @Column(name = "display_name", nullable = false)
  private String displayName;

  @Nullable
  @Column(name = "avatar_url")
  private String avatarUrl;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AppUserStatus status;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Nullable
  @Column(name = "last_login_at")
  private Instant lastLoginAt;

  protected AppUserEntity() {}

  public static AppUserEntity pending(
      String email, String displayName, @Nullable String avatarUrl, Instant authenticatedAt) {
    return create(email, displayName, avatarUrl, authenticatedAt, AppUserStatus.PENDING);
  }

  public static AppUserEntity active(
      String email, String displayName, @Nullable String avatarUrl, Instant authenticatedAt) {
    return create(email, displayName, avatarUrl, authenticatedAt, AppUserStatus.ACTIVE);
  }

  private static AppUserEntity create(
      String email,
      String displayName,
      @Nullable String avatarUrl,
      Instant authenticatedAt,
      AppUserStatus status) {
    AppUserEntity user = new AppUserEntity();
    user.email = email;
    user.displayName = displayName;
    user.avatarUrl = avatarUrl;
    user.status = status;
    user.lastLoginAt = authenticatedAt;
    return user;
  }

  public UUID persistedId() {
    return Objects.requireNonNull(id, "user must be persisted before its ID is read");
  }

  public AppUserStatus status() {
    return status;
  }

  public String email() {
    return email;
  }

  public String displayName() {
    return displayName;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public void activate() {
    if (status != AppUserStatus.PENDING) {
      throw new IllegalStateException("Only a pending user can be activated");
    }
    status = AppUserStatus.ACTIVE;
  }

  public void reject() {
    if (status != AppUserStatus.PENDING) {
      throw new IllegalStateException("Only a pending user can be rejected");
    }
    status = AppUserStatus.REJECTED;
  }

  public boolean recordLoginProfile(
      String displayName, @Nullable String avatarUrl, Instant authenticatedAt) {
    if (lastLoginAt != null && authenticatedAt.isBefore(lastLoginAt)) {
      return false;
    }
    this.displayName = displayName;
    this.avatarUrl = avatarUrl;
    this.lastLoginAt = authenticatedAt;
    return true;
  }
}
