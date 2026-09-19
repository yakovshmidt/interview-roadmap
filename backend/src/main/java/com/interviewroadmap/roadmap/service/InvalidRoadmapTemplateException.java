package com.interviewroadmap.roadmap.service;

public final class InvalidRoadmapTemplateException extends RuntimeException {

  public InvalidRoadmapTemplateException() {
    super("The roadmap template request is invalid");
  }
}
