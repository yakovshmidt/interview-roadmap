package com.interviewroadmap.identity.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Carries the remember-me choice through the short-lived Google OAuth session. */
public final class RememberMePreferenceFilter extends OncePerRequestFilter {

  private static final String GOOGLE_AUTHORIZATION_PATH = "/oauth2/authorization/google";

  private final RememberMeSessionManager sessionManager;

  public RememberMePreferenceFilter(RememberMeSessionManager sessionManager) {
    this.sessionManager = sessionManager;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (GOOGLE_AUTHORIZATION_PATH.equals(request.getServletPath())) {
      sessionManager.capturePreference(request);
    }
    filterChain.doFilter(request, response);
  }
}
