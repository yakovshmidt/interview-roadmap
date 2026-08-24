package com.interviewroadmap.catalog.api.mapper;

import com.interviewroadmap.catalog.api.model.response.TopicResponse;
import com.interviewroadmap.catalog.api.model.response.TrackResponse;
import com.interviewroadmap.catalog.api.model.response.TracksResponse;
import com.interviewroadmap.catalog.application.Topic;
import com.interviewroadmap.catalog.application.Track;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TrackResponseMapper {

  public TracksResponse toResponse(List<Track> tracks) {
    return new TracksResponse(tracks.stream().map(this::toResponse).toList());
  }

  private TrackResponse toResponse(Track track) {
    return new TrackResponse(
        track.slug(), track.title(), track.topics().stream().map(this::toResponse).toList());
  }

  private TopicResponse toResponse(Topic topic) {
    return new TopicResponse(topic.slug(), topic.title(), topic.summary(), topic.position());
  }
}
