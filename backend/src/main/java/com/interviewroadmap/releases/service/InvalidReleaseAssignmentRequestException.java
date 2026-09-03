package com.interviewroadmap.releases.service;

public class InvalidReleaseAssignmentRequestException extends RuntimeException {

  public InvalidReleaseAssignmentRequestException() {
    super("releaseId is required");
  }
}
