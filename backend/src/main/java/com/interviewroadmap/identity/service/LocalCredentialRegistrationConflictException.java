package com.interviewroadmap.identity.service;

public final class LocalCredentialRegistrationConflictException extends RuntimeException {

  public LocalCredentialRegistrationConflictException() {
    super("The username or email is already registered");
  }
}
