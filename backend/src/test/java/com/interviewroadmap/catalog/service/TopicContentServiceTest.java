package com.interviewroadmap.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.repository.TopicContentReferenceRepository;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TopicContentServiceTest {

  private static final String CONTENT_REFERENCE =
      "curriculum/algorithms/arrays-and-lists/material.yaml";
  private static final String CONTENT_SHA256 = "a".repeat(64);

  @Test
  void validatesAndLoadsTheRequestedContentReference() {
    TopicContent content = content();
    TopicContentReference reference = validReference();
    TopicContentRepository repository = requestedReference -> content;
    TopicContentReferenceRepository referenceRepository = (track, topic) -> Optional.empty();
    TopicContentService service =
        new TopicContentService(repository, referenceRepository, new TopicContentValidator());

    assertThat(service.getContent(reference)).isSameAs(content);
  }

  @Test
  void resolvesAndLoadsTopicContent() {
    TopicContent content = content();
    TopicContentReference reference = validReference();
    TopicContentRepository repository = requestedReference -> content;
    TopicContentReferenceRepository referenceRepository = (track, topic) -> Optional.of(reference);
    TopicContentService service =
        new TopicContentService(repository, referenceRepository, new TopicContentValidator());

    assertThat(service.findContent("algorithms", "arrays-and-lists")).containsSame(content);
  }

  @Test
  void returnsEmptyWhenTheRequestedTopicDoesNotExist() {
    TopicContentRepository repository =
        ignored -> {
          throw new AssertionError("Content repository must not be called for a missing topic");
        };
    TopicContentReferenceRepository versionRepository = (track, topic) -> Optional.empty();
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());

    assertThat(service.findContent("algorithms", "arrays-and-lists")).isEmpty();
  }

  @Test
  void rejectsInvalidLookupBeforeCallingTheReferenceRepository() {
    TopicContentRepository repository = ignored -> content();
    TopicContentReferenceRepository versionRepository =
        (track, topic) -> {
          throw new AssertionError("Reference repository must not be called for invalid input");
        };
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());

    assertThatThrownBy(() -> service.findContent("Algorithms", "arrays-and-lists"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("keys are invalid");
  }

  @Test
  void rejectsInvalidContentBeforeCallingTheRepository() {
    TopicContentRepository repository =
        ignored -> {
          throw new AssertionError("Repository must not be called for invalid content");
        };
    TopicContentReferenceRepository versionRepository = (track, topic) -> Optional.empty();
    TopicContentService service =
        new TopicContentService(repository, versionRepository, new TopicContentValidator());
    TopicContentReference invalidReference =
        new TopicContentReference(
            "Algorithms", "arrays-and-lists", CONTENT_REFERENCE, CONTENT_SHA256);

    assertThatThrownBy(() -> service.getContent(invalidReference))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("keys are invalid");
  }

  private TopicContentReference validReference() {
    return new TopicContentReference(
        "algorithms", "arrays-and-lists", CONTENT_REFERENCE, CONTENT_SHA256);
  }

  private TopicContent content() {
    TopicArticle article =
        new TopicArticle(
            "material-array-list",
            "algorithms",
            "arrays-and-lists",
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
