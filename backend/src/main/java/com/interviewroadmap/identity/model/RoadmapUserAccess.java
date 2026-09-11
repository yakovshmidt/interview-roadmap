package com.interviewroadmap.identity.model;

import java.util.Set;
import java.util.UUID;

public record RoadmapUserAccess(boolean administrator, Set<UUID> grantedTrackIds) {

  public RoadmapUserAccess {
    grantedTrackIds = Set.copyOf(grantedTrackIds);
  }
}
