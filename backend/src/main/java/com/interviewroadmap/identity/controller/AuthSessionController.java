package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.model.response.CsrfTokenResponse;
import com.interviewroadmap.identity.model.response.SessionResponse;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.AccountAccessService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthSessionController {

  private final AccountAccessService accountAccessService;

  public AuthSessionController(AccountAccessService accountAccessService) {
    this.accountAccessService = accountAccessService;
  }

  @GetMapping("/session")
  public SessionResponse session(@Nullable Authentication authentication) {
    if (authentication == null
        || !(authentication.getPrincipal() instanceof ProvisionedOidcUser oidcUser)) {
      return SessionResponse.anonymous();
    }
    UUID userId = oidcUser.authenticatedUser().id();
    return accountAccessService
        .findStatus(userId)
        .map(status -> SessionResponse.authenticated(userId, status))
        .orElseGet(SessionResponse::anonymous);
  }

  @GetMapping("/csrf")
  public ResponseEntity<CsrfTokenResponse> csrf(
      @Nullable Authentication authentication, HttpServletRequest request) {
    if (authentication == null || !(authentication.getPrincipal() instanceof ProvisionedOidcUser)) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
    return ResponseEntity.ok(
        new CsrfTokenResponse(
            csrfToken.getToken(), csrfToken.getHeaderName(), csrfToken.getParameterName()));
  }
}
