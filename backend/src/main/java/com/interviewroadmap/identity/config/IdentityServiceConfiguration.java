package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.repository.GoogleAccountRepository;
import com.interviewroadmap.identity.repository.postgres.TransactionalGoogleLogin;
import com.interviewroadmap.identity.service.GoogleLogin;
import com.interviewroadmap.identity.service.GoogleLoginService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IdentityServiceConfiguration {

  @Bean
  GoogleLogin googleLogin(GoogleAccountRepository accountRepository) {
    return new TransactionalGoogleLogin(new GoogleLoginService(accountRepository));
  }
}
