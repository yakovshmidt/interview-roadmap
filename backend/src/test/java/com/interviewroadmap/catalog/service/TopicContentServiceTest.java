package com.interviewroadmap.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TopicContentServiceTest {

  private static final String CONTENT_REFERENCE =
      "curriculum/algorithms/arrays-and-lists/v1/material.yaml";
  private static final String CONTENT_SHA256 = "a".repeat(64);

  @Test
  void validatesAndLoadsTheRequestedContentVersion() {
    TopicContent content = content();
    TopicContentVersion version = validVersion();
    TopicContentRepository repository = requestedVersion -> content;
    TopicContentVersionRepository versionRepository = (track, topic, number) -> Optional.empty();
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());

    assertThat(service.getContent(version)).isSameAs(content);
  }

  @Test
  void resolvesAndLoadsAnExactContentVersion() {
    TopicContent content = content();
    TopicContentVersion version = validVersion();
    TopicContentRepository repository = requestedVersion -> content;
    TopicContentVersionRepository versionRepository =
        (track, topic, number) -> Optional.of(version);
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());

    assertThat(service.findContent("algorithms", "arrays-and-lists", 1)).containsSame(content);
  }

  @Test
  void returnsEmptyWhenTheRequestedContentVersionDoesNotExist() {
    TopicContentRepository repository =
        ignored -> {
          throw new AssertionError("Content repository must not be called for a missing version");
        };
    TopicContentVersionRepository versionRepository = (track, topic, number) -> Optional.empty();
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());

    assertThat(service.findContent("algorithms", "arrays-and-lists", 2)).isEmpty();
  }

  @Test
  void rejectsInvalidLookupBeforeCallingTheVersionRepository() {
    TopicContentRepository repository = ignored -> content();
    TopicContentVersionRepository versionRepository =
        (track, topic, number) -> {
          throw new AssertionError("Version repository must not be called for invalid input");
        };
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());

    assertThatThrownBy(() -> service.findContent("Algorithms", "arrays-and-lists", 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("slugs are invalid");
  }

  @Test
  void rejectsInvalidContentBeforeCallingTheRepository() {
    TopicContentRepository repository =
        ignored -> {
          throw new AssertionError("Repository must not be called for invalid content");
        };
    TopicContentVersionRepository versionRepository = (track, topic, number) -> Optional.empty();
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());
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

  private TopicContent content() {
    TopicArticle article =
        new TopicArticle(
            "algorithms",
            "arrays-and-lists",
            1,
            "Arrays & Lists",
            "Learn the trade-offs.",
            "Article");
    return new TopicContent(
        article,
        List.of(),
        new TopicQuiz("quiz", "Quiz", "MANUAL_REVIEW", List.of()),
        "Outro",
        List.of());
  }
}
