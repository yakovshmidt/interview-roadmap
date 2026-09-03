package com.interviewroadmap.catalog.service;

public final class ActiveTrackNotFoundException extends RuntimeException {

  public ActiveTrackNotFoundException(String trackKey) {
    super("Active track not found: " + trackKey);
  }
}
