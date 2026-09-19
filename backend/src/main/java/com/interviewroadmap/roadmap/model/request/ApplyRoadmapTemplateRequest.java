package com.interviewroadmap.roadmap.model.request;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record ApplyRoadmapTemplateRequest(
    @Nullable UUID templateId,
    @Nullable Long expectedTemplateVersion,
    @Nullable Long expectedRoadmapVersion) {}
