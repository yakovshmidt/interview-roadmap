package com.interviewroadmap.identity.service;

public final class InvalidTrackGrantRequestException extends RuntimeException {

  public InvalidTrackGrantRequestException() {
    super("Track key must be a lowercase slug of at most 100 characters");
  }
}
