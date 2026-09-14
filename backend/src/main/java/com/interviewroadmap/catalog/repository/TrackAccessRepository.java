package com.interviewroadmap.catalog.repository;

import java.util.List;
import java.util.UUID;

public interface TrackAccessRepository {

  List<UUID> findAccessibleTrackIds(UUID userId);

  List<UUID> findPersonalRoadmapExcludedTrackIds(UUID userId);

  boolean hasAccessToTrack(UUID userId, UUID trackId);
}
