package com.interviewroadmap.roadmap.model.entity;

import java.io.Serializable;
import java.util.UUID;

public record UserRoadmapTerminalEdgeId(UUID userId, RoadmapTerminal terminal, UUID trackId)
    implements Serializable {}
