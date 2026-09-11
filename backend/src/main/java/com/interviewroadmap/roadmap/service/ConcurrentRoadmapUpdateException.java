package com.interviewroadmap.roadmap.service;

public final class ConcurrentRoadmapUpdateException extends RuntimeException {

  public ConcurrentRoadmapUpdateException() {
    super("The roadmap changed while this update was being applied; retry with the latest graph");
  }
}
