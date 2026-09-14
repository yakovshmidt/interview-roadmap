package com.interviewroadmap.identity.security;

import org.springframework.security.authentication.AuthenticationServiceException;

public final class AuthenticationCapacityException extends AuthenticationServiceException {

  public AuthenticationCapacityException() {
    super("Authentication capacity is temporarily exhausted");
  }
}
