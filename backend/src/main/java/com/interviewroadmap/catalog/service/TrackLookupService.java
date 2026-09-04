package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.model.entity.TrackReference;
import com.interviewroadmap.catalog.repository.TrackEntityRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TrackLookupService {

  private final TrackEntityRepository trackRepository;

  public TrackLookupService(TrackEntityRepository trackRepository) {
    this.trackRepository = trackRepository;
  }

  @Transactional(readOnly = true)
  public TrackReference requireActive(String trackKey) {
    return trackRepository
        .findByKeyAndAvailability(trackKey, TrackAvailability.ACTIVE)
        .map(track -> track.reference())
        .orElseThrow(() -> new ActiveTrackNotFoundException(trackKey));
  }

  @Transactional(readOnly = true)
  public List<TrackReference> listActive() {
    return trackRepository
        .findAllByAvailabilityOrderByPositionAsc(TrackAvailability.ACTIVE)
        .stream()
        .map(track -> track.reference())
        .toList();
  }
}
