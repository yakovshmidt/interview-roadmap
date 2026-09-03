package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.TrackGrantStatus;
import com.interviewroadmap.identity.repository.TrackGrantRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class TrackAccessService {

  private final TrackGrantRepository grantRepository;
  private final Clock clock;

  public TrackAccessService(TrackGrantRepository grantRepository, Clock clock) {
    this.grantRepository = grantRepository;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public boolean hasActiveGrant(UUID userId, UUID trackId) {
    return grantRepository.existsActiveAt(
        userId, trackId, TrackGrantStatus.ACTIVE, clock.instant());
  }
}
