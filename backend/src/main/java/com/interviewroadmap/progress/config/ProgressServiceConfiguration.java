package com.interviewroadmap.progress.config;

import com.interviewroadmap.progress.repository.TopicCheckpointCompletionRepository;
import com.interviewroadmap.progress.service.TopicProgressService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProgressServiceConfiguration {

  @Bean
  TopicProgressService topicProgressService(
      TopicCheckpointCompletionRepository completionRepository, Clock applicationClock) {
    return new TopicProgressService(completionRepository, applicationClock);
  }
}
