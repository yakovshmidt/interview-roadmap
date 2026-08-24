package com.interviewroadmap.catalog.api;

import com.interviewroadmap.catalog.api.mapper.TrackResponseMapper;
import com.interviewroadmap.catalog.api.model.response.TracksResponse;
import com.interviewroadmap.catalog.application.TrackCatalog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/tracks")
public class TrackController {

  private final TrackCatalog trackCatalog;
  private final TrackResponseMapper responseMapper;

  public TrackController(TrackCatalog trackCatalog, TrackResponseMapper responseMapper) {
    this.trackCatalog = trackCatalog;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  public TracksResponse listTracks() {
    return responseMapper.toResponse(trackCatalog.listTracks());
  }
}
