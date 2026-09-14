package com.interviewroadmap.identity.model;

import java.util.Set;
import java.util.UUID;

public record RoadmapUserAccess(
    boolean administrator, Set<UUID> grantedTrackIds, Set<UUID> revokedTrackIds) {

  public RoadmapUserAccess {
    grantedTrackIds = Set.copyOf(grantedTrackIds);
    revokedTrackIds = Set.copyOf(revokedTrackIds);
  }
}
