package com.interviewroadmap.catalog.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.catalog.application.PublicTopic;
import com.interviewroadmap.catalog.application.PublicTrack;
import com.interviewroadmap.catalog.application.PublicTrackCatalog;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PublicTrackControllerTest {

  @Test
  void returnsOnlyPublicTrackAndTopicMetadata() throws Exception {
    PublicTrackCatalog catalog =
        () ->
            List.of(
                new PublicTrack(
                    "algorithms",
                    "Algorithms",
                    List.of(
                        new PublicTopic(
                            "arrays-and-lists", "Arrays & Lists", "Learn the trade-offs.", 1))));
    MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PublicTrackController(catalog)).build();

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
