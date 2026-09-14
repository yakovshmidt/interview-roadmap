package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.Map;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

public final class ProvisionedOidcUser implements OidcUser, RoadmapUserPrincipal, Serializable {

  @Serial private static final long serialVersionUID = 1L;

  private final OidcUser delegate;
  private final AuthenticatedUser authenticatedUser;

  public ProvisionedOidcUser(OidcUser delegate, AuthenticatedUser authenticatedUser) {
    this.delegate = delegate;
    this.authenticatedUser = authenticatedUser;
  }

  @Override
  public AuthenticatedUser authenticatedUser() {
    return authenticatedUser;
  }

  @Override
  public Map<String, Object> getClaims() {
    return delegate.getClaims();
  }

  @Override
  public Map<String, Object> getAttributes() {
    return delegate.getAttributes();
  }

  @Override
  public OidcUserInfo getUserInfo() {
    return delegate.getUserInfo();
  }

  @Override
  public OidcIdToken getIdToken() {
    return delegate.getIdToken();
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return delegate.getAuthorities();
  }

  @Override
  public String getName() {
    return delegate.getName();
  }
}
