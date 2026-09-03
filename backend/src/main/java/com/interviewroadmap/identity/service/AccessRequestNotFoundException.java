package com.interviewroadmap.identity.service;

import java.util.UUID;

public final class AccessRequestNotFoundException extends RuntimeException {

  public AccessRequestNotFoundException(UUID requestId) {
    super("Access request not found: " + requestId);
  }
}
