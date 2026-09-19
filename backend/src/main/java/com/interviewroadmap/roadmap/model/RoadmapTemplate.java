package com.interviewroadmap.roadmap.model;

import java.util.List;
import java.util.UUID;

public record RoadmapTemplate(
    UUID id,
    String name,
    String description,
    long version,
    List<String> trackKeys,
    List<RoadmapEdge> edges,
    List<RoadmapNodePosition> nodes,
    List<String> startTrackKeys,
    List<String> endTrackKeys) {}
