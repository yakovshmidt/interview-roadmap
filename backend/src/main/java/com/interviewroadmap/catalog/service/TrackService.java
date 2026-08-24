package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.repository.TrackRepository;
import java.util.List;

public final class TrackService {

  private final TrackRepository trackRepository;

  public TrackService(TrackRepository trackRepository) {
    this.trackRepository = trackRepository;
  }

  public List<Track> listTracks() {
    return trackRepository.listTracks();
  }
}
