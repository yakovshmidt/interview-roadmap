package com.interviewroadmap.roadmap.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record ReplaceRoadmapRequest(
    @Nullable @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long expectedVersion,
    @Nullable @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<RoadmapEdgeRequest> edges,
    @Nullable @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        List<RoadmapNodePositionRequest> nodes,
    @Nullable List<String> startTrackKeys,
    @Nullable List<String> endTrackKeys) {}
