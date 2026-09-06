package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

public final class GoogleLoginHandler
    implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

  private static final Logger LOGGER = LoggerFactory.getLogger(GoogleLoginHandler.class);

  private final URI frontendBaseUrl;

  public GoogleLoginHandler(URI frontendBaseUrl) {
    this.frontendBaseUrl = frontendBaseUrl;
  }

  @Override
  public void onAuthenticationSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException, ServletException {
    if (!(authentication.getPrincipal() instanceof ProvisionedOidcUser oidcUser)) {
      throw new ServletException("Expected a provisioned OIDC user");
    }

    AppUserStatus status = oidcUser.authenticatedUser().status();
    String path =
        switch (status) {
          case ACTIVE -> "/";
          case SUSPENDED -> "/access-unavailable";
        };
    redirect(response, path);
  }

  @Override
  public void onAuthenticationFailure(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) {
    String errorCode =
        exception instanceof OAuth2AuthenticationException oauthException
            ? oauthException.getError().getErrorCode()
            : "authentication_failure";
    LOGGER.warn("Google sign-in failed with OAuth error code: {}", errorCode);
    redirect(response, "/login-error");
  }

  private void redirect(HttpServletResponse response, String path) {
    response.setStatus(HttpStatus.SEE_OTHER.value());
    response.setHeader(HttpHeaders.LOCATION, frontendBaseUrl.resolve(path).toString());
  }
}
