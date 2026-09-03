package com.interviewroadmap.identity.model.response;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record SessionResponse(
    boolean authenticated,
    @Nullable UUID userId,
    @Nullable AppUserStatus status,
    boolean administrator) {

  public static SessionResponse anonymous() {
    return new SessionResponse(false, null, null, false);
  }

  public static SessionResponse authenticated(
      UUID userId, AppUserStatus status, boolean administrator) {
    return new SessionResponse(true, userId, status, administrator);
  }
}
