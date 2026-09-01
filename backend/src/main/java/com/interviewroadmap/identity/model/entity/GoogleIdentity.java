package com.interviewroadmap.identity.model.entity;

import java.util.Locale;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class GoogleIdentity {

  private static final String GOOGLE_ISSUER = "https://accounts.google.com";
  private static final String LEGACY_GOOGLE_ISSUER = "accounts.google.com";

  private final String issuer;
  private final String subject;
  private final String email;
  private final String displayName;
  private final @Nullable String avatarUrl;

  private GoogleIdentity(
      String issuer, String subject, String email, String displayName, @Nullable String avatarUrl) {
    this.issuer = issuer;
    this.subject = subject;
    this.email = email;
    this.displayName = displayName;
    this.avatarUrl = avatarUrl;
  }

  public static GoogleIdentity verified(
      String issuer,
      String subject,
      String email,
      boolean emailVerified,
      String displayName,
      @Nullable String avatarUrl) {
    if (!emailVerified) {
      throw new IllegalArgumentException("Google email must be verified");
    }
    return new GoogleIdentity(
        canonicalIssuer(issuer),
        requireText(subject, "subject"),
        requireText(email, "email").toLowerCase(Locale.ROOT),
        requireText(displayName, "displayName"),
        normalizeOptional(avatarUrl));
  }

  public String issuer() {
    return issuer;
  }

  public String subject() {
    return subject;
  }

  public String email() {
    return email;
  }

  public String displayName() {
    return displayName;
  }

  public @Nullable String avatarUrl() {
    return avatarUrl;
  }

  private static String canonicalIssuer(String issuer) {
    String normalized = requireText(issuer, "issuer");
    if (normalized.equals(GOOGLE_ISSUER) || normalized.equals(LEGACY_GOOGLE_ISSUER)) {
      return GOOGLE_ISSUER;
    }
    throw new IllegalArgumentException("Unsupported Google issuer");
  }

  private static String requireText(String value, String fieldName) {
    String normalized = Objects.requireNonNull(value, fieldName).strip();
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return normalized;
  }

  private static @Nullable String normalizeOptional(@Nullable String value) {
    if (value == null) {
      return null;
    }
    String normalized = value.strip();
    return normalized.isEmpty() ? null : normalized;
  }
}
