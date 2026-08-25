package com.interviewroadmap.catalog.controller;

import com.interviewroadmap.catalog.mapper.TrackResponseMapper;
import com.interviewroadmap.catalog.model.response.TracksResponse;
import com.interviewroadmap.catalog.service.TrackService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/tracks")
public class TrackController {

  private final TrackService trackService;
  private final TrackResponseMapper responseMapper;

  public TrackController(TrackService trackService, TrackResponseMapper responseMapper) {
    this.trackService = trackService;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  public TracksResponse listTracks() {
    return responseMapper.toResponse(trackService.listTracks());
  }
}
