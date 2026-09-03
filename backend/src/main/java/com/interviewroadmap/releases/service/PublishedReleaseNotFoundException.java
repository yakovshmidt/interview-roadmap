package com.interviewroadmap.releases.service;

import java.util.UUID;

public class PublishedReleaseNotFoundException extends RuntimeException {

  public PublishedReleaseNotFoundException(UUID releaseId) {
    super("Published release not found: " + releaseId);
  }
}
