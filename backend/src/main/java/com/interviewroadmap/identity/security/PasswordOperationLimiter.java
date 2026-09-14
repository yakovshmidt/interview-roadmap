package com.interviewroadmap.identity.security;

import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

public final class PasswordOperationLimiter {

  private final Semaphore slots;

  public PasswordOperationLimiter(int maximumConcurrentOperations) {
    slots = new Semaphore(maximumConcurrentOperations);
  }

  public <T> T execute(Supplier<T> operation) {
    if (!slots.tryAcquire()) {
      throw new AuthenticationCapacityException();
    }
    try {
      return operation.get();
    } finally {
      slots.release();
    }
  }
}
