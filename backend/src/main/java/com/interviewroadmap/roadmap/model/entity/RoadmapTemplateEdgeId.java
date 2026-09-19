package com.interviewroadmap.roadmap.model.entity;

import java.io.Serializable;
import java.util.UUID;

public record RoadmapTemplateEdgeId(UUID templateId, UUID predecessorTrackId, UUID successorTrackId)
    implements Serializable {}
