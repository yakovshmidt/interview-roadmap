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

  @Column(name = "email_verified", nullable = false)
  private boolean emailVerified;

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

  public static AppUserEntity active(
      String email, String displayName, @Nullable String avatarUrl, Instant authenticatedAt) {
    AppUserEntity user = new AppUserEntity();
    user.email = email;
    user.emailVerified = true;
    user.displayName = displayName;
    user.avatarUrl = avatarUrl;
    user.status = AppUserStatus.ACTIVE;
    user.lastLoginAt = authenticatedAt;
    return user;
  }

  public static AppUserEntity local(String email, String displayName) {
    AppUserEntity user = new AppUserEntity();
    user.email = email;
    user.emailVerified = false;
    user.displayName = displayName;
    user.status = AppUserStatus.ACTIVE;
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

  public boolean emailVerified() {
    return emailVerified;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public void setEmail(String email) {
    this.email = email;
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
