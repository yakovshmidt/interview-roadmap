package com.interviewroadmap.identity.model.entity;

import java.time.Instant;
import java.util.UUID;

public record UserSummary(
    UUID userId,
    String email,
    boolean emailVerified,
    String displayName,
    AppUserStatus status,
    Instant createdAt,
    boolean administrator) {}
