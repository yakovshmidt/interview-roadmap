package com.interviewroadmap.catalog.repository.classpath;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TrackRepository;
import com.interviewroadmap.catalog.repository.classpath.mapper.TopicContentResourceMapper;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClasspathRepositoryConfiguration {

  @Bean
  ClasspathCurriculumReader curriculumReader() {
    return new ClasspathCurriculumReader(
        ClasspathRepositoryConfiguration.class.getClassLoader(),
        new ObjectMapper(new YAMLFactory()));
  }

  @Bean
  CurriculumResourceValidator curriculumResourceValidator() {
    return new CurriculumResourceValidator();
  }

  @Bean
  TopicContentResourceMapper topicContentResourceMapper() {
    return new TopicContentResourceMapper();
  }

  @Bean
  TrackRepository trackRepository(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    return new ClasspathTrackRepository(reader, validator);
  }

  @Bean
  TopicContentRepository topicContentRepository(
      ClasspathCurriculumReader reader,
      CurriculumResourceValidator validator,
      TopicContentResourceMapper mapper) {
    return new ClasspathTopicContentRepository(reader, validator, mapper);
  }
}
