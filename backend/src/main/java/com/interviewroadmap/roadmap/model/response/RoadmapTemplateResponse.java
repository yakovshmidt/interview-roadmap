package com.interviewroadmap.roadmap.model.response;

import java.util.List;
import java.util.UUID;

public record RoadmapTemplateResponse(
    UUID id,
    String name,
    String description,
    long version,
    List<String> trackKeys,
    List<RoadmapEdgeResponse> edges,
    List<RoadmapNodePositionResponse> nodes,
    List<String> startTrackKeys,
    List<String> endTrackKeys) {}
