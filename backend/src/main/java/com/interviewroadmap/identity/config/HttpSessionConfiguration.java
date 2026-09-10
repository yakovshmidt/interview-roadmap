package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.security.RememberMePreferenceFilter;
import com.interviewroadmap.identity.security.RememberMeSessionManager;
import java.time.Duration;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.session.jdbc.config.annotation.SpringSessionTransactionManager;

@Configuration
class HttpSessionConfiguration {

  @Bean
  RememberMeSessionManager rememberMeSessionManager(
      @Value("${interview-roadmap.remember-me-duration:30d}") Duration rememberedSessionDuration) {
    return new RememberMeSessionManager(rememberedSessionDuration);
  }

  @Bean
  RememberMePreferenceFilter rememberMePreferenceFilter(
      RememberMeSessionManager rememberMeSessionManager) {
    return new RememberMePreferenceFilter(rememberMeSessionManager);
  }

  @Bean
  FilterRegistrationBean<RememberMePreferenceFilter> rememberMeFilterRegistration(
      RememberMePreferenceFilter rememberMePreferenceFilter) {
    FilterRegistrationBean<RememberMePreferenceFilter> registration =
        new FilterRegistrationBean<>(rememberMePreferenceFilter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  @SpringSessionTransactionManager
  JdbcTransactionManager springSessionTransactionManager(DataSource dataSource) {
    return new JdbcTransactionManager(dataSource);
  }
}
