package com.interviewroadmap.identity.model.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

public record AuthenticatedUser(UUID id, AppUserStatus status) implements Serializable {

  @Serial private static final long serialVersionUID = 1L;
}
