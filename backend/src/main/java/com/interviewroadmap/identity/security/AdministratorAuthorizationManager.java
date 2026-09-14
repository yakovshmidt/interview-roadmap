package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.service.AccountAccessService;
import java.util.function.Supplier;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

public final class AdministratorAuthorizationManager
    implements AuthorizationManager<RequestAuthorizationContext> {

  private final AccountAccessService accountAccessService;

  public AdministratorAuthorizationManager(AccountAccessService accountAccessService) {
    this.accountAccessService = accountAccessService;
  }

  @Override
  public AuthorizationResult authorize(
      Supplier<? extends Authentication> authenticationSupplier,
      RequestAuthorizationContext context) {
    Authentication authentication = authenticationSupplier.get();
    if (authentication == null
        || !(authentication.getPrincipal() instanceof RoadmapUserPrincipal principal)) {
      return new AuthorizationDecision(false);
    }
    return new AuthorizationDecision(
        accountAccessService.isActiveAdministrator(principal.authenticatedUser().id()));
  }
}
