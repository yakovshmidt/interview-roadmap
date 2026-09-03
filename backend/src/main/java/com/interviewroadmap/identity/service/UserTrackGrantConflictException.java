package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import java.util.UUID;

public final class UserTrackGrantConflictException extends RuntimeException {

  public UserTrackGrantConflictException(UUID userId, AppUserStatus status) {
    super("User %s has status %s and cannot receive a track grant".formatted(userId, status));
  }
}
