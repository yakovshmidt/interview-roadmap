package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.security.ActiveAccountAuthorizationManager;
import com.interviewroadmap.identity.security.GoogleLoginHandler;
import com.interviewroadmap.identity.security.GoogleOidcUserService;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import java.net.URI;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class OAuthSecurityConfiguration {

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      ActiveAccountAuthorizationManager activeAccountAuthorizationManager,
      ObjectProvider<GoogleOidcUserService> oidcUserServiceProvider,
      ObjectProvider<GoogleLoginHandler> loginHandlerProvider)
      throws Exception {
    http.authorizeHttpRequests(
        authorize ->
            authorize
                .requestMatchers(
                    "/error", "/actuator/health", "/api/v1/public/**", "/api/v1/preview/**")
                .permitAll()
                .requestMatchers("/oauth2/**", "/login/**")
                .permitAll()
                .anyRequest()
                .access(activeAccountAuthorizationManager));

    GoogleOidcUserService oidcUserService = oidcUserServiceProvider.getIfAvailable();
    GoogleLoginHandler loginHandler = loginHandlerProvider.getIfAvailable();
    if (oidcUserService != null && loginHandler != null) {
      http.oauth2Login(
          oauth ->
              oauth
                  .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                  .successHandler(loginHandler)
                  .failureHandler(loginHandler));
    }
    return http.build();
  }

  @Bean
  ActiveAccountAuthorizationManager activeAccountAuthorizationManager(
      AccountAccessService accountAccessService) {
    return new ActiveAccountAuthorizationManager(accountAccessService);
  }

  @Bean
  @Profile("oauth")
  Clock googleLoginClock() {
    return Clock.systemUTC();
  }

  @Bean
  @Profile("oauth")
  OidcUserService oidcUserService() {
    return new OidcUserService();
  }

  @Bean
  @Profile("oauth")
  GoogleOidcUserService googleOidcUserService(
      OidcUserService oidcUserService,
      GoogleLoginService googleLoginService,
      Clock googleLoginClock) {
    return new GoogleOidcUserService(oidcUserService, googleLoginService, googleLoginClock);
  }

  @Bean
  @Profile("oauth")
  GoogleLoginHandler googleLoginHandler(
      @Value("${interview-roadmap.frontend-base-url}") URI frontendBaseUrl) {
    return new GoogleLoginHandler(frontendBaseUrl);
  }
}
