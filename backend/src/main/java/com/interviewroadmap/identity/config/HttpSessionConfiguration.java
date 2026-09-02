package com.interviewroadmap.identity.config;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.session.jdbc.config.annotation.SpringSessionTransactionManager;

@Configuration
class HttpSessionConfiguration {

  @Bean
  @SpringSessionTransactionManager
  JdbcTransactionManager springSessionTransactionManager(DataSource dataSource) {
    return new JdbcTransactionManager(dataSource);
  }
}
