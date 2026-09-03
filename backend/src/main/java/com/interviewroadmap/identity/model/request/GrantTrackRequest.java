package com.interviewroadmap.identity.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

public record GrantTrackRequest(
    @Nullable
        @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            pattern = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
            maxLength = 100)
        String trackKey) {}
