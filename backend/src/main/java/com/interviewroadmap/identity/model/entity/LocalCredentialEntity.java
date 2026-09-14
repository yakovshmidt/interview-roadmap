package com.interviewroadmap.identity.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "local_credential")
public class LocalCredentialEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(nullable = false)
  private String username;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected LocalCredentialEntity() {}

  public static LocalCredentialEntity create(UUID userId, String username, String passwordHash) {
    LocalCredentialEntity credential = new LocalCredentialEntity();
    credential.userId = Objects.requireNonNull(userId);
    credential.username = Objects.requireNonNull(username);
    credential.passwordHash = Objects.requireNonNull(passwordHash);
    return credential;
  }

  public UUID userId() {
    return userId;
  }

  public String username() {
    return username;
  }

  public String passwordHash() {
    return passwordHash;
  }
}
