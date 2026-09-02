package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.GoogleLoginServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IdentityServiceConfiguration {

  @Bean
  AccountAccessService accountAccessService(AppUserRepository userRepository) {
    return new AccountAccessService(userRepository);
  }

  @Bean
  GoogleLoginService googleLoginService(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AccessRequestRepository accessRequestRepository) {
    return new GoogleLoginServiceImpl(
        userRepository, identityRepository, roleRepository, accessRequestRepository);
  }
}
