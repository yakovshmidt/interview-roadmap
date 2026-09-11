package com.interviewroadmap.progress.config;

import com.interviewroadmap.catalog.service.LearnerProgressCatalogService;
import com.interviewroadmap.catalog.service.LearnerTopicContentService;
import com.interviewroadmap.progress.repository.TopicCheckpointCompletionRepository;
import com.interviewroadmap.progress.service.LearnerProgressSummaryService;
import com.interviewroadmap.progress.service.LearnerTopicProgressService;
import com.interviewroadmap.progress.service.TopicProgressService;
import com.interviewroadmap.progress.service.validator.TopicCheckpointCatalog;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProgressServiceConfiguration {

  @Bean
  TopicCheckpointCatalog topicCheckpointCatalog() {
    return new TopicCheckpointCatalog();
  }

  @Bean
  TopicProgressService topicProgressService(
      TopicCheckpointCompletionRepository completionRepository, Clock applicationClock) {
    return new TopicProgressService(completionRepository, applicationClock);
  }

  @Bean
  LearnerTopicProgressService learnerTopicProgressService(
      LearnerTopicContentService topicContentService,
      TopicProgressService topicProgressService,
      TopicCheckpointCatalog checkpointCatalog) {
    return new LearnerTopicProgressService(
        topicContentService, topicProgressService, checkpointCatalog);
  }

  @Bean
  LearnerProgressSummaryService learnerProgressSummaryService(
      LearnerProgressCatalogService catalogService,
      TopicCheckpointCompletionRepository completionRepository,
      TopicCheckpointCatalog checkpointCatalog) {
    return new LearnerProgressSummaryService(
        catalogService, completionRepository, checkpointCatalog);
  }
}
