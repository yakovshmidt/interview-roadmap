package com.interviewroadmap.identity.model.entity;

import java.time.Instant;
import java.util.UUID;

public record AccessRequestSummary(
    UUID requestId,
    UUID userId,
    String email,
    String displayName,
    AccessRequestStatus status,
    Instant requestedAt) {}
