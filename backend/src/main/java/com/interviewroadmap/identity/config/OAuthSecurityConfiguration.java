package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.security.ActiveAccountAuthorizationManager;
import com.interviewroadmap.identity.security.AdministratorAuthorizationManager;
import com.interviewroadmap.identity.security.AuthenticationRequestGuardFilter;
import com.interviewroadmap.identity.security.GoogleLoginHandler;
import com.interviewroadmap.identity.security.GoogleOidcUserService;
import com.interviewroadmap.identity.security.LocalCredentialAuthenticationProvider;
import com.interviewroadmap.identity.security.LocalLoginHandler;
import com.interviewroadmap.identity.security.PasswordOperationLimiter;
import com.interviewroadmap.identity.security.RememberMePreferenceFilter;
import com.interviewroadmap.identity.security.RememberMeSessionManager;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.LocalCredentialService;
import java.net.URI;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
class OAuthSecurityConfiguration {

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      ActiveAccountAuthorizationManager activeAccountAuthorizationManager,
      AdministratorAuthorizationManager administratorAuthorizationManager,
      LogoutSuccessHandler logoutSuccessHandler,
      RememberMePreferenceFilter rememberMePreferenceFilter,
      AuthenticationRequestGuardFilter authenticationRequestGuardFilter,
      LocalCredentialAuthenticationProvider localCredentialAuthenticationProvider,
      LocalLoginHandler localLoginHandler,
      ObjectProvider<GoogleOidcUserService> oidcUserServiceProvider,
      ObjectProvider<GoogleLoginHandler> loginHandlerProvider)
      throws Exception {
    http.authorizeHttpRequests(
        authorize ->
            authorize
                .requestMatchers(
                    "/error",
                    "/actuator/health",
                    "/api/v1/public/**",
                    "/api/v1/preview/**",
                    "/v3/api-docs/**",
                    "/swagger-ui.html",
                    "/swagger-ui/**")
                .permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/session", "/api/v1/auth/csrf")
                .permitAll()
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/login",
                    "/api/v1/auth/logout",
                    "/api/v1/auth/registrations")
                .permitAll()
                .requestMatchers("/oauth2/**", "/login/**")
                .permitAll()
                .requestMatchers("/actuator/**")
                .access(administratorAuthorizationManager)
                .requestMatchers("/api/v1/admin/**")
                .access(administratorAuthorizationManager)
                .anyRequest()
                .access(activeAccountAuthorizationManager));
    http.requestCache(requestCache -> requestCache.disable());
    CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
    csrfTokenRepository.setHeaderName("X-CSRF-TOKEN");
    http.csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository));
    http.exceptionHandling(
        exceptions ->
            exceptions.defaultAuthenticationEntryPointFor(
                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                PathPatternRequestMatcher.pathPattern("/api/**")));
    http.addFilterBefore(
        rememberMePreferenceFilter, OAuth2AuthorizationRequestRedirectFilter.class);
    http.addFilterBefore(
        authenticationRequestGuardFilter, UsernamePasswordAuthenticationFilter.class);
    http.authenticationProvider(localCredentialAuthenticationProvider);
    http.formLogin(
        form ->
            form.loginProcessingUrl("/api/v1/auth/login")
                .usernameParameter("identifier")
                .successHandler(localLoginHandler)
                .failureHandler(localLoginHandler)
                .permitAll());
    http.logout(
        logout ->
            logout
                .logoutUrl("/api/v1/auth/logout")
                .logoutSuccessHandler(logoutSuccessHandler)
                .invalidateHttpSession(true)
                .deleteCookies("SESSION"));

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
  AdministratorAuthorizationManager administratorAuthorizationManager(
      AccountAccessService accountAccessService) {
    return new AdministratorAuthorizationManager(accountAccessService);
  }

  @Bean
  LogoutSuccessHandler logoutSuccessHandler() {
    return new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT);
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
  }

  @Bean
  PasswordOperationLimiter passwordOperationLimiter() {
    return new PasswordOperationLimiter(8);
  }

  @Bean
  AuthenticationRequestGuardFilter authenticationRequestGuardFilter(Clock applicationClock) {
    return new AuthenticationRequestGuardFilter(applicationClock);
  }

  @Bean
  LocalCredentialAuthenticationProvider localCredentialAuthenticationProvider(
      LocalCredentialService localCredentialService) {
    return new LocalCredentialAuthenticationProvider(localCredentialService);
  }

  @Bean
  LocalLoginHandler localLoginHandler(RememberMeSessionManager rememberMeSessionManager) {
    return new LocalLoginHandler(rememberMeSessionManager);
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
      Clock applicationClock) {
    return new GoogleOidcUserService(oidcUserService, googleLoginService, applicationClock);
  }

  @Bean
  @Profile("oauth")
  GoogleLoginHandler googleLoginHandler(
      @Value("${interview-roadmap.frontend-base-url}") URI frontendBaseUrl,
      RememberMeSessionManager rememberMeSessionManager) {
    return new GoogleLoginHandler(frontendBaseUrl, rememberMeSessionManager);
  }
}
