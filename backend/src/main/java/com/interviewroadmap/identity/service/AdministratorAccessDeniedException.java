package com.interviewroadmap.identity.service;

public final class AdministratorAccessDeniedException extends RuntimeException {

  public AdministratorAccessDeniedException() {
    super("An active administrator account is required");
  }
}
