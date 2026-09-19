package com.interviewroadmap.roadmap.service;

import java.util.UUID;

public final class RoadmapTemplateNotFoundException extends RuntimeException {

  public RoadmapTemplateNotFoundException(UUID templateId) {
    super("Roadmap template %s was not found".formatted(templateId));
  }
}
