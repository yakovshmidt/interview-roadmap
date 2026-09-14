package com.interviewroadmap.roadmap.model;

import java.util.List;

public record RoadmapGraph(
    long version,
    List<RoadmapEdge> edges,
    List<RoadmapNodePosition> nodes,
    List<String> startTrackKeys,
    List<String> endTrackKeys) {}
