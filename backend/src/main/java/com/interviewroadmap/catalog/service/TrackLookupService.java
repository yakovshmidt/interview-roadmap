package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.LearningTrackReference;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.repository.LearningTrackRepository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public class TrackLookupService {

  private final LearningTrackRepository trackRepository;

  public TrackLookupService(LearningTrackRepository trackRepository) {
    this.trackRepository = trackRepository;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public LearningTrackReference lockActive(String trackKey) {
    return trackRepository
        .findByKeyAndAvailability(trackKey, TrackAvailability.ACTIVE)
        .map(track -> track.reference())
        .orElseThrow(() -> new ActiveTrackNotFoundException(trackKey));
  }
}
