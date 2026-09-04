package com.interviewroadmap.identity.service.mapper;

import com.interviewroadmap.identity.model.entity.TrackGrantOption;
import com.interviewroadmap.identity.model.response.TrackGrantOptionResponse;
import com.interviewroadmap.identity.model.response.TrackGrantOptionsResponse;
import java.util.List;

public final class TrackGrantResponseMapper {

  public TrackGrantOptionsResponse toResponse(List<TrackGrantOption> options) {
    return new TrackGrantOptionsResponse(options.stream().map(this::toResponse).toList());
  }

  private TrackGrantOptionResponse toResponse(TrackGrantOption option) {
    return new TrackGrantOptionResponse(option.trackKey(), option.title(), option.granted());
  }
}
