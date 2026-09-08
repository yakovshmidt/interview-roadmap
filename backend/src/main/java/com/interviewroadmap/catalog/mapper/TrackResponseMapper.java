package com.interviewroadmap.catalog.mapper;

import com.interviewroadmap.catalog.model.entity.Topic;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.response.TopicAvailabilityResponse;
import com.interviewroadmap.catalog.model.response.TopicResponse;
import com.interviewroadmap.catalog.model.response.TrackResponse;
import com.interviewroadmap.catalog.model.response.TracksResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TrackResponseMapper {

  public TracksResponse toResponse(List<Track> tracks) {
    return new TracksResponse(tracks.stream().map(this::toResponse).toList());
  }

  private TrackResponse toResponse(Track track) {
    return new TrackResponse(
        track.key(), track.title(), track.topics().stream().map(this::toResponse).toList());
  }

  private TopicResponse toResponse(Topic topic) {
    return new TopicResponse(
        topic.key(),
        topic.title(),
        topic.summary(),
        topic.position(),
        topic.kind(),
        TopicAvailabilityResponse.valueOf(topic.availability().name()),
        topic.children().stream().map(this::toResponse).toList());
  }
}
