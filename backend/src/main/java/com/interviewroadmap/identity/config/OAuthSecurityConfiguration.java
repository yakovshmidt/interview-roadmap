package com.interviewroadmap.identity.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class OAuthSecurityConfiguration {

  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(
        authorize ->
            authorize
                .requestMatchers(
                    "/error", "/actuator/health", "/api/v1/public/**", "/api/v1/preview/**")
                .permitAll()
                .requestMatchers("/oauth2/**", "/login/**")
                .permitAll()
                .anyRequest()
                .authenticated());
    return http.build();
  }
}
