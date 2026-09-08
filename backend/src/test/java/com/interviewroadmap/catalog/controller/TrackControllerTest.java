package com.interviewroadmap.catalog.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.catalog.mapper.TrackResponseMapper;
import com.interviewroadmap.catalog.model.entity.Topic;
import com.interviewroadmap.catalog.model.entity.TopicKind;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.repository.TrackRepository;
import com.interviewroadmap.catalog.service.TrackService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class TrackControllerTest {

  @Test
  void returnsOnlyTrackAndTopicMetadata() throws Exception {
    TrackRepository repository =
        () ->
            List.of(
                new Track(
                    "algorithms",
                    "Algorithms",
                    List.of(
                        new Topic(
                            "arrays-and-lists",
                            "Arrays & Lists",
                            "Learn the trade-offs.",
                            1,
                            TopicKind.MATERIAL,
                            TrackAvailability.ACTIVE,
                            List.of()))));
    MockMvc mockMvc =
        MockMvcBuilders.standaloneSetup(
                new TrackController(new TrackService(repository), new TrackResponseMapper()))
            .build();

    mockMvc
        .perform(get("/api/v1/public/tracks"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(
            content()
                .json(
                    """
                    {
                      "tracks": [
                        {
                          "key": "algorithms",
                          "title": "Algorithms",
                          "topics": [
                            {
                              "key": "arrays-and-lists",
                              "title": "Arrays & Lists",
                              "summary": "Learn the trade-offs.",
                              "position": 1,
                              "kind": "MATERIAL",
                              "availability": "ACTIVE",
                              "children": []
                            }
                          ]
                        }
                      ]
                    }
                    """,
                    JsonCompareMode.STRICT));
  }
}
