package com.interviewroadmap.releases.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record AssignReleaseRequest(
    @Nullable @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID releaseId,
    @Nullable Instant availableFrom) {}
