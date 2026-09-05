package com.interviewroadmap.progress.service.validator;

import com.interviewroadmap.catalog.model.entity.TopicContent;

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
}
