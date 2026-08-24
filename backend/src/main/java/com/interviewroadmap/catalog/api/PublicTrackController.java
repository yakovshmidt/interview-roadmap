package com.interviewroadmap.catalog.api;

import com.interviewroadmap.catalog.application.PublicTopic;
import com.interviewroadmap.catalog.application.PublicTrack;
import com.interviewroadmap.catalog.application.PublicTrackCatalog;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/tracks")
class PublicTrackController {

  private final PublicTrackCatalog publicTrackCatalog;

  PublicTrackController(PublicTrackCatalog publicTrackCatalog) {
    this.publicTrackCatalog = publicTrackCatalog;
  }

  @GetMapping
  PublicTracksResponse listTracks() {
    List<PublicTrackResponse> tracks =
        publicTrackCatalog.listTracks().stream().map(PublicTrackResponse::from).toList();

    return new PublicTracksResponse(tracks);
  }

  private record PublicTracksResponse(List<PublicTrackResponse> tracks) {}

  private record PublicTrackResponse(String slug, String title, List<PublicTopicResponse> topics) {

    private static PublicTrackResponse from(PublicTrack track) {
      return new PublicTrackResponse(
          track.slug(),
          track.title(),
          track.topics().stream().map(PublicTopicResponse::from).toList());
    }
  }

  private record PublicTopicResponse(String slug, String title, String summary, int position) {

    private static PublicTopicResponse from(PublicTopic topic) {
      return new PublicTopicResponse(
          topic.slug(), topic.title(), topic.summary(), topic.position());
    }
  }
}
