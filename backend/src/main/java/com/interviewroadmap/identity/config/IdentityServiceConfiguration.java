package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.GoogleLoginServiceImpl;
import com.interviewroadmap.identity.service.validator.AdministratorEmailAllowlist;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IdentityServiceConfiguration {

  @Bean
  AdministratorEmailAllowlist administratorEmailAllowlist(
      @Value("${interview-roadmap.administrator-emails:}") String configuredEmails) {
    return new AdministratorEmailAllowlist(configuredEmails);
  }

  @Bean
  AccountAccessService accountAccessService(AppUserRepository userRepository) {
    return new AccountAccessService(userRepository);
  }

  @Bean
  GoogleLoginService googleLoginService(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AccessRequestRepository accessRequestRepository,
      AdminAuditLogRepository adminAuditLogRepository,
      AdministratorEmailAllowlist administratorEmailAllowlist) {
    return new GoogleLoginServiceImpl(
        userRepository,
        identityRepository,
        roleRepository,
        accessRequestRepository,
        adminAuditLogRepository,
        administratorEmailAllowlist);
  }
}
