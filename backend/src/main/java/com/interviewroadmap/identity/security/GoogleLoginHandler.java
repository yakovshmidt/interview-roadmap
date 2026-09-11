package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.shared.observability.HttpRequestObservabilityFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Set;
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
  private static final Set<String> LOGGABLE_OAUTH_ERROR_CODES =
      Set.of(
          "access_denied",
          "authorization_request_not_found",
          "client_registration_not_found",
          "invalid_client",
          "invalid_grant",
          "invalid_id_token",
          "invalid_nonce",
          "invalid_request",
          "invalid_scope",
          "server_error",
          "temporarily_unavailable",
          "unauthorized_client",
          "unsupported_grant_type");

  private final URI frontendBaseUrl;
  private final RememberMeSessionManager rememberMeSessionManager;

  public GoogleLoginHandler(
      URI frontendBaseUrl, RememberMeSessionManager rememberMeSessionManager) {
    this.frontendBaseUrl = frontendBaseUrl;
    this.rememberMeSessionManager = rememberMeSessionManager;
  }

  @Override
  public void onAuthenticationSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException, ServletException {
    if (!(authentication.getPrincipal() instanceof ProvisionedOidcUser oidcUser)) {
      throw new ServletException("Expected a provisioned OIDC user");
    }

    AppUserStatus status = oidcUser.authenticatedUser().status();
    rememberMeSessionManager.applyAfterAuthentication(request);
    String path =
        switch (status) {
          case ACTIVE -> "/";
          case SUSPENDED -> "/access-unavailable";
        };
    LOGGER.info(
        "event=google_login_succeeded requestId={} accountStatus={}",
        HttpRequestObservabilityFilter.currentRequestId(request),
        status);
    redirect(response, path);
  }

  @Override
  public void onAuthenticationFailure(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) {
    rememberMeSessionManager.clearPreference(request);
    String errorCode =
        exception instanceof OAuth2AuthenticationException oauthException
            ? oauthException.getError().getErrorCode()
            : "authentication_failure";
    LOGGER.warn(
        "event=google_login_failed requestId={} oauthErrorCode={} failureType={}",
        HttpRequestObservabilityFilter.currentRequestId(request),
        safeOAuthErrorCode(errorCode),
        deepestCauseType(exception));
    redirect(response, "/login-error");
  }

  private static String deepestCauseType(AuthenticationException exception) {
    Throwable cause = exception;
    int remainingDepth = 20;
    while (remainingDepth-- > 0 && cause.getCause() != null && cause.getCause() != cause) {
      cause = cause.getCause();
    }
    return cause.getClass().getSimpleName();
  }

  private static String safeOAuthErrorCode(String value) {
    return LOGGABLE_OAUTH_ERROR_CODES.contains(value) ? value : "unknown";
  }

  private void redirect(HttpServletResponse response, String path) {
    response.setStatus(HttpStatus.SEE_OTHER.value());
    response.setHeader(HttpHeaders.LOCATION, frontendBaseUrl.resolve(path).toString());
  }
}
