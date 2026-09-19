package com.interviewroadmap.roadmap.model.entity;

import java.io.Serializable;
import java.util.UUID;

public record RoadmapTemplateTrackId(UUID templateId, UUID trackId) implements Serializable {}
