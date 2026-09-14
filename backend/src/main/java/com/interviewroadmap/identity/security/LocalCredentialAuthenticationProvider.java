package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.service.LocalCredentialService;
import com.interviewroadmap.identity.service.LocalCredentialService.LocalAuthentication;
import java.util.List;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

public final class LocalCredentialAuthenticationProvider implements AuthenticationProvider {

  private final LocalCredentialService credentialService;

  public LocalCredentialAuthenticationProvider(LocalCredentialService credentialService) {
    this.credentialService = credentialService;
  }

  @Override
  public Authentication authenticate(Authentication authentication) throws AuthenticationException {
    LocalAuthentication result =
        credentialService.authenticate(
            authentication.getName(), authentication.getCredentials().toString());
    LocalAccountPrincipal principal = new LocalAccountPrincipal(result.user(), result.username());
    return UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());
  }

  @Override
  public boolean supports(Class<?> authentication) {
    return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
  }
}
