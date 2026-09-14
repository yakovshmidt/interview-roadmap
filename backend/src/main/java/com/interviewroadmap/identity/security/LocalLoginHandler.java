package com.interviewroadmap.identity.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

public final class LocalLoginHandler
    implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

  private final RememberMeSessionManager rememberMeSessionManager;

  public LocalLoginHandler(RememberMeSessionManager rememberMeSessionManager) {
    this.rememberMeSessionManager = rememberMeSessionManager;
  }

  @Override
  public void onAuthenticationSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
    rememberMeSessionManager.capturePreference(request);
    rememberMeSessionManager.applyAfterAuthentication(request);
    response.setStatus(HttpStatus.NO_CONTENT.value());
  }

  @Override
  public void onAuthenticationFailure(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException {
    rememberMeSessionManager.clearPreference(request);
    if (exception instanceof AuthenticationCapacityException) {
      response.setHeader("Retry-After", "1");
      response.sendError(HttpStatus.TOO_MANY_REQUESTS.value());
      return;
    }
    response.sendError(HttpStatus.UNAUTHORIZED.value());
  }
}
