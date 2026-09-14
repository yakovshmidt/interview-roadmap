package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/** Password-free principal safe to persist in the server-side HTTP session. */
public final class LocalAccountPrincipal implements RoadmapUserPrincipal, Serializable {

  @Serial private static final long serialVersionUID = 1L;

  private final AuthenticatedUser authenticatedUser;
  private final String username;

  public LocalAccountPrincipal(AuthenticatedUser authenticatedUser, String username) {
    this.authenticatedUser = Objects.requireNonNull(authenticatedUser);
    this.username = Objects.requireNonNull(username);
  }

  @Override
  public AuthenticatedUser authenticatedUser() {
    return authenticatedUser;
  }

  public String username() {
    return username;
  }
}
