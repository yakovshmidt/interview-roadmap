package com.interviewroadmap.progress.service.validator;

import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class TopicCheckpointCatalog {

  public boolean contains(TopicContent content, String checkpointKey) {
    if (content.article().checkpointKey().equals(checkpointKey)
        || content.problems().stream().anyMatch(problem -> problem.id().equals(checkpointKey))
        || content.resources().stream().anyMatch(resource -> resource.id().equals(checkpointKey))) {
      return true;
    }

    return content.quiz() != null
        && content.quiz().questions().stream()
            .anyMatch(question -> question.id().equals(checkpointKey));
  }

  public Set<String> requiredKeys(TopicContent content) {
    Stream<String> quizQuestionKeys =
        content.quiz() == null
            ? Stream.empty()
            : content.quiz().questions().stream().map(question -> question.id());

    return Stream.of(
            Stream.of(content.article().checkpointKey()),
            content.problems().stream()
                .filter(problem -> problem.requirement() == ContentRequirement.REQUIRED)
                .map(problem -> problem.id()),
            quizQuestionKeys,
            content.resources().stream()
                .filter(resource -> resource.requirement() == ContentRequirement.REQUIRED)
                .filter(resource -> resource.completionPolicy().equals("MANUAL"))
                .map(resource -> resource.id()))
        .flatMap(stream -> stream)
        .collect(Collectors.toUnmodifiableSet());
  }
}
