package com.interviewroadmap.roadmap.service;

public final class InvalidRoadmapException extends RuntimeException {

  private final String code;

  private InvalidRoadmapException(String code, String message) {
    super(message);
    this.code = code;
  }

  public static InvalidRoadmapException invalidRequest() {
    return new InvalidRoadmapException("INVALID_ROADMAP", "Roadmap edges are invalid");
  }

  public static InvalidRoadmapException inaccessibleTrack() {
    return new InvalidRoadmapException(
        "ROADMAP_TRACK_NOT_ACCESSIBLE", "Every roadmap track must be accessible to the user");
  }

  public static InvalidRoadmapException cycle() {
    return new InvalidRoadmapException("ROADMAP_CYCLE", "A roadmap cannot contain a cycle");
  }

  public static InvalidRoadmapException endpoints() {
    return new InvalidRoadmapException(
        "ROADMAP_ENDPOINTS_REQUIRED",
        "Every roadmap track must be connected between Start and End");
  }

  public String code() {
    return code;
  }
}
