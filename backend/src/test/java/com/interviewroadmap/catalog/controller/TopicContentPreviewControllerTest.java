package com.interviewroadmap.catalog.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.catalog.mapper.TopicContentPreviewResponseMapper;
import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicProblem;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.model.entity.TopicQuizQuestion;
import com.interviewroadmap.catalog.model.entity.TopicResource;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import com.interviewroadmap.catalog.service.TopicContentService;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class TopicContentPreviewControllerTest {

  @Test
  void returnsTheSelectedLocalPreviewContent() throws Exception {
    TopicContentVersionRepository versionRepository =
        (trackKey, topicKey, versionNumber) ->
            Optional.of(
                new com.interviewroadmap.catalog.model.entity.TopicContentVersion(
                    trackKey,
                    topicKey,
                    versionNumber,
                    "curriculum/algorithms/arrays-and-lists/v1/material.yaml",
                    "a".repeat(64)));
    TopicContentRepository contentRepository = version -> previewContent();
    MockMvc mockMvc =
        MockMvcBuilders.standaloneSetup(
                new TopicContentPreviewController(
                    new TopicContentService(
                        contentRepository, versionRepository, new TopicContentValidator()),
                    new TopicContentPreviewResponseMapper()))
            .build();

    mockMvc
        .perform(get("/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/1"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(
            content()
                .json(
                    """
                    {
                      "article": {
                        "title": "Arrays & Lists",
                        "summary": "Compare their trade-offs.",
                        "markdown": "# Arrays"
                      },
                      "problems": [
                        {
                          "id": "problem-running-sum",
                          "position": 1,
                          "requirement": "REQUIRED",
                          "sourceGroup": "Easy",
                          "provider": "LEETCODE",
                          "title": "Running Sum",
                          "url": "https://leetcode.com/problems/running-sum-of-1d-array/",
                          "note": null
                        }
                      ],
                      "quiz": {
                        "id": "quiz-arrays",
                        "title": "Quiz",
                        "completionPolicy": "MANUAL",
                        "questions": [
                          {
                            "id": "quiz-array-access",
                            "type": "REVEAL_ANSWER",
                            "prompt": "What is the access complexity?",
                            "answer": "O(1)"
                          }
                        ]
                      },
                      "outroMarkdown": "Keep practising.",
                      "resources": [
                        {
                          "id": "resource-arrays-101",
                          "position": 1,
                          "requirement": "OPTIONAL",
                          "completionPolicy": "MANUAL",
                          "title": "Arrays 101",
                          "url": "https://leetcode.com/explore/"
                        }
                      ]
                    }
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void returnsNotFoundWhenTheVersionDoesNotExist() throws Exception {
    TopicContentVersionRepository versionRepository =
        (trackKey, topicKey, versionNumber) -> Optional.empty();
    TopicContentRepository contentRepository = version -> previewContent();
    MockMvc mockMvc =
        MockMvcBuilders.standaloneSetup(
                new TopicContentPreviewController(
                    new TopicContentService(
                        contentRepository, versionRepository, new TopicContentValidator()),
                    new TopicContentPreviewResponseMapper()))
            .build();

    mockMvc
        .perform(get("/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/2"))
        .andExpect(status().isNotFound());
  }

  @Test
  void returnsNullSectionsForAReadingOnlyMaterial() throws Exception {
    TopicContentVersionRepository versionRepository =
        (trackKey, topicKey, versionNumber) ->
            Optional.of(
                new com.interviewroadmap.catalog.model.entity.TopicContentVersion(
                    trackKey,
                    topicKey,
                    versionNumber,
                    "curriculum/algorithms/leetcode-problem-solving/v1/material.yaml",
                    "a".repeat(64)));
    TopicContentRepository contentRepository =
        version ->
            new TopicContent(
                new TopicArticle(
                    "algorithms",
                    "leetcode-problem-solving",
                    1,
                    "How to solve LeetCode problems effectively",
                    "A repeatable problem-solving process.",
                    "# Article"),
                List.of(),
                null,
                null,
                List.of());
    MockMvc mockMvc =
        MockMvcBuilders.standaloneSetup(
                new TopicContentPreviewController(
                    new TopicContentService(
                        contentRepository, versionRepository, new TopicContentValidator()),
                    new TopicContentPreviewResponseMapper()))
            .build();

    mockMvc
        .perform(
            get("/api/v1/preview/tracks/algorithms/topics/leetcode-problem-solving/versions/1"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {
                      "article": {
                        "title": "How to solve LeetCode problems effectively",
                        "summary": "A repeatable problem-solving process.",
                        "markdown": "# Article"
                      },
                      "problems": [],
                      "quiz": null,
                      "outroMarkdown": null,
                      "resources": []
                    }
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void returnsBadRequestForInvalidPathVariables() throws Exception {
    TopicContentVersionRepository versionRepository =
        (trackKey, topicKey, versionNumber) -> Optional.empty();
    TopicContentRepository contentRepository = version -> previewContent();
    MockMvc mockMvc =
        MockMvcBuilders.standaloneSetup(
                new TopicContentPreviewController(
                    new TopicContentService(
                        contentRepository, versionRepository, new TopicContentValidator()),
                    new TopicContentPreviewResponseMapper()))
            .build();

    mockMvc
        .perform(get("/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/0"))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(get("/api/v1/preview/tracks/not_valid/topics/arrays-and-lists/versions/1"))
        .andExpect(status().isBadRequest());
  }

  private TopicContent previewContent() {
    return new TopicContent(
        new TopicArticle(
            "algorithms",
            "arrays-and-lists",
            1,
            "Arrays & Lists",
            "Compare their trade-offs.",
            "# Arrays"),
        List.of(
            new TopicProblem(
                "problem-running-sum",
                1,
                ContentRequirement.REQUIRED,
                "Easy",
                "LEETCODE",
                "Running Sum",
                "https://leetcode.com/problems/running-sum-of-1d-array/",
                null)),
        new TopicQuiz(
            "quiz-arrays",
            "Quiz",
            "MANUAL",
            List.of(
                new TopicQuizQuestion(
                    "quiz-array-access",
                    "REVEAL_ANSWER",
                    "What is the access complexity?",
                    "O(1)"))),
        "Keep practising.",
        List.of(
            new TopicResource(
                "resource-arrays-101",
                1,
                ContentRequirement.OPTIONAL,
                "MANUAL",
                "Arrays 101",
                "https://leetcode.com/explore/")));
  }
}
