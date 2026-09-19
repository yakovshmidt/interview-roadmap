package com.interviewroadmap.roadmap.model.request;

import java.util.List;
import org.jspecify.annotations.Nullable;

public record SaveRoadmapTemplateRequest(
    @Nullable Long expectedVersion,
    @Nullable String name,
    @Nullable String description,
    @Nullable List<String> trackKeys,
    @Nullable List<RoadmapEdgeRequest> edges,
    @Nullable List<RoadmapNodePositionRequest> nodes,
    @Nullable List<String> startTrackKeys,
    @Nullable List<String> endTrackKeys) {}
