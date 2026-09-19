package com.interviewroadmap.roadmap.model.response;

import java.util.List;

public record RoadmapResponse(
    long version,
    List<RoadmapEdgeResponse> edges,
    List<RoadmapNodePositionResponse> nodes,
    List<String> startTrackKeys,
    List<String> endTrackKeys) {}
