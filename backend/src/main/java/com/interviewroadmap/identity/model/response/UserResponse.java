package com.interviewroadmap.identity.model.response;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID userId,
    String email,
    boolean emailVerified,
    String displayName,
    AppUserStatus status,
    Instant createdAt,
    boolean administrator) {}
