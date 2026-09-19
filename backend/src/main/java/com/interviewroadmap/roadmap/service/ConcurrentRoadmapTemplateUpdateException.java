package com.interviewroadmap.roadmap.service;

public final class ConcurrentRoadmapTemplateUpdateException extends RuntimeException {

  public ConcurrentRoadmapTemplateUpdateException() {
    super("The roadmap template changed while it was being edited");
  }
}
