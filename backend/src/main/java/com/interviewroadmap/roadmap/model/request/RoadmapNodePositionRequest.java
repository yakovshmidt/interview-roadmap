package com.interviewroadmap.roadmap.model.request;

import org.jspecify.annotations.Nullable;

public record RoadmapNodePositionRequest(@Nullable String trackKey, int x, int y) {}
