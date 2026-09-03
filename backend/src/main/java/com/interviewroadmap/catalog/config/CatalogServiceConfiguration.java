package com.interviewroadmap.catalog.config;

import com.interviewroadmap.catalog.repository.LearningTrackRepository;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import com.interviewroadmap.catalog.repository.TrackRepository;
import com.interviewroadmap.catalog.service.TopicContentService;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.catalog.service.TrackService;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CatalogServiceConfiguration {

  @Bean
  TopicContentValidator topicContentValidator() {
    return new TopicContentValidator();
  }

  @Bean
  TrackService trackService(TrackRepository trackRepository) {
    return new TrackService(trackRepository);
  }

  @Bean
  TrackLookupService trackLookupService(LearningTrackRepository learningTrackRepository) {
    return new TrackLookupService(learningTrackRepository);
  }

  @Bean
  TopicContentService topicContentService(
      TopicContentRepository topicContentRepository,
      TopicContentVersionRepository topicContentVersionRepository,
      TopicContentValidator validator) {
    return new TopicContentService(
        topicContentRepository, topicContentVersionRepository, validator);
  }
}
