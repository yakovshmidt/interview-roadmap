package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

public final class GoogleLoginHandler
    implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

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
          case PENDING -> "/pending";
          case REJECTED, SUSPENDED -> "/access-unavailable";
        };
    redirect(response, path);
  }

  @Override
  public void onAuthenticationFailure(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) {
    redirect(response, "/login-error");
  }

  private void redirect(HttpServletResponse response, String path) {
    response.setStatus(HttpStatus.SEE_OTHER.value());
    response.setHeader(HttpHeaders.LOCATION, frontendBaseUrl.resolve(path).toString());
  }
}
