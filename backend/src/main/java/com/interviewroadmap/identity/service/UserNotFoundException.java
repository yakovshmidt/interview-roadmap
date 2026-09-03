package com.interviewroadmap.identity.service;

import java.util.UUID;

public final class UserNotFoundException extends RuntimeException {

  public UserNotFoundException(UUID userId) {
    super("User not found: " + userId);
  }
}
