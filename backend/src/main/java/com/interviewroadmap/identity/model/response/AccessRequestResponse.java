package com.interviewroadmap.identity.model.response;

import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import java.time.Instant;
import java.util.UUID;

public record AccessRequestResponse(
    UUID requestId,
    UUID userId,
    String email,
    String displayName,
    AccessRequestStatus status,
    Instant requestedAt) {}
