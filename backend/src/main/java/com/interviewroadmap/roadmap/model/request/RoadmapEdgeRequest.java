package com.interviewroadmap.roadmap.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

public record RoadmapEdgeRequest(
    @Nullable @Schema(requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 100)
        String fromTrackKey,
    @Nullable @Schema(requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 100)
        String toTrackKey) {}
