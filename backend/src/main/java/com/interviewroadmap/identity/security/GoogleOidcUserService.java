package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.service.GoogleEmailAlreadyRegisteredException;
import com.interviewroadmap.identity.service.GoogleLoginService;
import java.net.URL;
import java.time.Clock;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

public final class GoogleOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

  private static final String PROVISIONING_ERROR = "google_account_provisioning_failed";

  private final OAuth2UserService<OidcUserRequest, OidcUser> delegate;
  private final GoogleLoginService googleLoginService;
  private final Clock clock;

  public GoogleOidcUserService(
      OAuth2UserService<OidcUserRequest, OidcUser> delegate,
      GoogleLoginService googleLoginService,
      Clock clock) {
    this.delegate = delegate;
    this.googleLoginService = googleLoginService;
    this.clock = clock;
  }

  @Override
  public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
    OidcUser oidcUser = delegate.loadUser(userRequest);
    try {
      URL issuer = oidcUser.getIssuer();
      if (issuer == null) {
        throw new IllegalArgumentException("Google issuer is required");
      }
      String email = requireClaim(oidcUser.getEmail(), "Google email is required");
      String displayName = displayName(oidcUser.getFullName(), email);
      GoogleIdentity identity =
          GoogleIdentity.verified(
              issuer.toString(),
              requireClaim(oidcUser.getSubject(), "Google subject is required"),
              email,
              Boolean.TRUE.equals(oidcUser.getEmailVerified()),
              displayName,
              oidcUser.getPicture());
      AuthenticatedUser authenticatedUser =
          googleLoginService.authenticate(identity, clock.instant());
      return new ProvisionedOidcUser(oidcUser, authenticatedUser);
    } catch (GoogleEmailAlreadyRegisteredException
        | IllegalArgumentException
        | DataAccessException exception) {
      throw new OAuth2AuthenticationException(
          new OAuth2Error(PROVISIONING_ERROR),
          "Google account could not be provisioned",
          exception);
    }
  }

  private static String requireClaim(@Nullable String value, String message) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(message);
    }
    return value;
  }

  private static String displayName(@Nullable String fullName, String email) {
    return fullName == null || fullName.isBlank() ? email : fullName;
  }
}
