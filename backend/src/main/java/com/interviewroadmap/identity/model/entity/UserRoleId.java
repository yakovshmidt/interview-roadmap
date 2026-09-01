package com.interviewroadmap.identity.model.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class UserRoleId implements Serializable {

  private UUID userId;
  private UserRole role;

  protected UserRoleId() {}

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof UserRoleId that)) {
      return false;
    }
    return Objects.equals(userId, that.userId) && role == that.role;
  }

  @Override
  public int hashCode() {
    return Objects.hash(userId, role);
  }
}
