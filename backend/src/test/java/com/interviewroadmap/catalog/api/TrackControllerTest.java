package com.interviewroadmap.catalog.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.catalog.api.mapper.TrackResponseMapper;
import com.interviewroadmap.catalog.application.Topic;
import com.interviewroadmap.catalog.application.Track;
import com.interviewroadmap.catalog.application.TrackCatalog;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class TrackControllerTest {

  @Test
  void returnsOnlyTrackAndTopicMetadata() throws Exception {
    TrackCatalog catalog =
        () ->
            List.of(
                new Track(
                    "algorithms",
                    "Algorithms",
                    List.of(
                        new Topic(
                            "arrays-and-lists", "Arrays & Lists", "Learn the trade-offs.", 1))));
    MockMvc mockMvc =
        MockMvcBuilders.standaloneSetup(new TrackController(catalog, new TrackResponseMapper()))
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
                          "slug": "algorithms",
                          "title": "Algorithms",
                          "topics": [
                            {
                              "slug": "arrays-and-lists",
                              "title": "Arrays & Lists",
                              "summary": "Learn the trade-offs.",
                              "position": 1
                            }
                          ]
                        }
                      ]
                    }
                    """,
                    JsonCompareMode.STRICT));
  }
}
