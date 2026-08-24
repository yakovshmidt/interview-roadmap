package com.interviewroadmap.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.List;
import org.junit.jupiter.api.Test;

class TopicContentServiceTest {

  private static final String CONTENT_REFERENCE =
      "curriculum/algorithms/arrays-and-lists/v1/material.yaml";
  private static final String CONTENT_SHA256 = "a".repeat(64);

  @Test
  void validatesAndLoadsTheRequestedContentVersion() {
    TopicArticle article =
        new TopicArticle(
            "algorithms",
            "arrays-and-lists",
            1,
            "Arrays & Lists",
            "Learn the trade-offs.",
            "Article");
    TopicContent content =
        new TopicContent(
            article,
            List.of(),
            new TopicQuiz("quiz", "Quiz", "MANUAL_REVIEW", List.of()),
            "Outro",
            List.of());
    TopicContentVersion version = validVersion();
    TopicContentRepository repository = requestedVersion -> content;
    TopicContentService service = new TopicContentService(repository, new TopicContentValidator());

    assertThat(service.getContent(version)).isSameAs(content);
  }

  @Test
  void rejectsInvalidContentBeforeCallingTheRepository() {
    TopicContentRepository repository =
        ignored -> {
          throw new AssertionError("Repository must not be called for invalid content");
        };
    TopicContentService service = new TopicContentService(repository, new TopicContentValidator());
    TopicContentVersion invalidVersion =
        new TopicContentVersion(
            "Algorithms", "arrays-and-lists", 1, CONTENT_REFERENCE, CONTENT_SHA256);

    assertThatThrownBy(() -> service.getContent(invalidVersion))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("slugs are invalid");
  }

  private TopicContentVersion validVersion() {
    return new TopicContentVersion(
        "algorithms", "arrays-and-lists", 1, CONTENT_REFERENCE, CONTENT_SHA256);
  }
}
