package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.repository.GoogleAccountRepository;
import com.interviewroadmap.identity.repository.GoogleLoginDelegate;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.GoogleLoginServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IdentityServiceConfiguration {

  @Bean
  GoogleLoginService googleLoginService(GoogleAccountRepository accountRepository) {
    return new GoogleLoginDelegate(new GoogleLoginServiceImpl(accountRepository));
  }
}
