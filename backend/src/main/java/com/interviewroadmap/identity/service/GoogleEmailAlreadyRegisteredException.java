package com.interviewroadmap.identity.service;

public final class GoogleEmailAlreadyRegisteredException extends RuntimeException {

  public GoogleEmailAlreadyRegisteredException() {
    super("The verified Google email is already registered");
  }
}
