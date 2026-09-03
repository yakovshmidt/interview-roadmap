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

@Entity
@Table(name = "external_identity")
public class ExternalIdentityEntity {

  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUserEntity user;

  @Column(name = "user_id", insertable = false, updatable = false)
  private UUID userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ExternalIdentityProvider provider;

  @Column(nullable = false)
  private String issuer;

  @Column(nullable = false)
  private String subject;

  @Column(name = "email_at_login", nullable = false)
  private String emailAtLogin;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected ExternalIdentityEntity() {}

  public static ExternalIdentityEntity google(
      AppUserEntity user, String issuer, String subject, String emailAtLogin) {
    ExternalIdentityEntity identity = new ExternalIdentityEntity();
    identity.user = user;
    identity.provider = ExternalIdentityProvider.GOOGLE;
    identity.issuer = issuer;
    identity.subject = subject;
    identity.emailAtLogin = emailAtLogin;
    return identity;
  }

  public AppUserEntity user() {
    return user;
  }

  public UUID persistedUserId() {
    return Objects.requireNonNull(userId, "identity must be persisted before its user ID is read");
  }

  public void recordLogin(String emailAtLogin) {
    this.emailAtLogin = emailAtLogin;
  }
}
