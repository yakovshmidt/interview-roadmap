package com.interviewroadmap.roadmap.model.response;

import java.util.UUID;

public record RoadmapTemplateSummaryResponse(
    UUID id, String name, String description, long version, int trackCount) {}
