package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import java.util.UUID;

public final class UserStatusConflictException extends RuntimeException {

  public UserStatusConflictException(
      UUID userId, AppUserStatus currentStatus, AppUserStatus requestedStatus) {
    super(
        "User %s has status %s and cannot become %s"
            .formatted(userId, currentStatus, requestedStatus));
  }
}
