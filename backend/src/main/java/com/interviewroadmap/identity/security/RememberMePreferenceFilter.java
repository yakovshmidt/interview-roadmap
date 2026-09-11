package com.interviewroadmap.identity.security;

import com.interviewroadmap.shared.observability.HttpRequestObservabilityFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/** Starts Google OAuth on the configured frontend origin and carries its remember-me choice. */
public final class RememberMePreferenceFilter extends OncePerRequestFilter {

  private static final String GOOGLE_AUTHORIZATION_PATH = "/oauth2/authorization/google";
  private static final Logger LOGGER = LoggerFactory.getLogger(RememberMePreferenceFilter.class);

  private final RememberMeSessionManager sessionManager;
  private final URI frontendBaseUrl;

  public RememberMePreferenceFilter(RememberMeSessionManager sessionManager, URI frontendBaseUrl) {
    this.sessionManager = sessionManager;
    this.frontendBaseUrl = frontendBaseUrl;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (GOOGLE_AUTHORIZATION_PATH.equals(request.getServletPath())) {
      if (!hasCanonicalOrigin(request)) {
        LOGGER.info(
            "event=oauth_origin_canonicalized requestId={}",
            HttpRequestObservabilityFilter.currentRequestId(request));
        response.setStatus(HttpStatus.SEE_OTHER.value());
        response.setHeader(HttpHeaders.LOCATION, canonicalAuthorizationUrl(request));
        return;
      }
      sessionManager.capturePreference(request);
    }
    filterChain.doFilter(request, response);
  }

  private boolean hasCanonicalOrigin(HttpServletRequest request) {
    return frontendBaseUrl.getScheme().equalsIgnoreCase(request.getScheme())
        && frontendBaseUrl.getHost().equalsIgnoreCase(request.getServerName())
        && effectivePort(frontendBaseUrl.getScheme(), frontendBaseUrl.getPort())
            == effectivePort(request.getScheme(), request.getServerPort());
  }

  private String canonicalAuthorizationUrl(HttpServletRequest request) {
    String target = frontendBaseUrl.resolve(GOOGLE_AUTHORIZATION_PATH).toString();
    return "true".equals(request.getParameter("remember-me"))
        ? target + "?remember-me=true"
        : target;
  }

  private static int effectivePort(String scheme, int port) {
    if (port >= 0) {
      return port;
    }
    return "https".equalsIgnoreCase(scheme) ? 443 : 80;
  }
}
