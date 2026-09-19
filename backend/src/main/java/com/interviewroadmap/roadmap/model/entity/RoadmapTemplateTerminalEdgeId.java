package com.interviewroadmap.roadmap.model.entity;

import java.io.Serializable;
import java.util.UUID;

public record RoadmapTemplateTerminalEdgeId(UUID templateId, RoadmapTerminal terminal, UUID trackId)
    implements Serializable {}
