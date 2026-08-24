package com.interviewroadmap.catalog.repository.postgres;

import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import org.jooq.DSLContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PostgresRepositoryConfiguration {

  @Bean
  TopicContentVersionRepository topicContentVersionRepository(DSLContext database) {
    return new JooqTopicContentVersionRepository(database);
  }
}
