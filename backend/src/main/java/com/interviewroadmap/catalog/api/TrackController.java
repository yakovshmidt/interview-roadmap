package com.interviewroadmap.catalog.api;

import com.interviewroadmap.catalog.application.Topic;
import com.interviewroadmap.catalog.application.Track;
import com.interviewroadmap.catalog.application.TrackCatalog;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/tracks")
public class TrackController {

  private final TrackCatalog trackCatalog;

  public TrackController(TrackCatalog trackCatalog) {
    this.trackCatalog = trackCatalog;
  }

  @GetMapping
  public TracksResponse listTracks() {
    List<TrackResponse> tracks =
        trackCatalog.listTracks().stream().map(TrackResponse::from).toList();

    return new TracksResponse(tracks);
  }

  public record TracksResponse(List<TrackResponse> tracks) {}

  public record TrackResponse(String slug, String title, List<TopicResponse> topics) {

    private static TrackResponse from(Track track) {
      return new TrackResponse(
          track.slug(), track.title(), track.topics().stream().map(TopicResponse::from).toList());
    }
  }

  public record TopicResponse(String slug, String title, String summary, int position) {

    private static TopicResponse from(Topic topic) {
      return new TopicResponse(topic.slug(), topic.title(), topic.summary(), topic.position());
    }
  }
}
