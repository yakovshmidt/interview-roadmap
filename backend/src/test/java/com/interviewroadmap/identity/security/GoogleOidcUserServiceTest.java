package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.service.GoogleLoginService;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

class GoogleOidcUserServiceTest {

  @Test
  void provisionsTheVerifiedGoogleIdentityBeforeReturningThePrincipal() throws Exception {
    OAuth2UserService<OidcUserRequest, OidcUser> delegate = mock();
    GoogleLoginService loginService = mock();
    OidcUserRequest request = mock();
    OidcUser googleUser = mock();
    Instant authenticatedAt = Instant.parse("2026-09-02T09:30:00Z");
    AuthenticatedUser authenticatedUser =
        new AuthenticatedUser(UUID.randomUUID(), AppUserStatus.PENDING);

    when(delegate.loadUser(request)).thenReturn(googleUser);
    when(googleUser.getIssuer()).thenReturn(URI.create("https://accounts.google.com").toURL());
    when(googleUser.getSubject()).thenReturn("google-subject");
    when(googleUser.getEmail()).thenReturn("LEARNER@example.com");
    when(googleUser.getEmailVerified()).thenReturn(true);
    when(googleUser.getFullName()).thenReturn("Learner Name");
    when(googleUser.getPicture()).thenReturn("https://example.com/avatar.png");
    doReturn(List.of(new SimpleGrantedAuthority("OIDC_USER"))).when(googleUser).getAuthorities();
    when(loginService.authenticate(any(), any())).thenReturn(authenticatedUser);

    GoogleOidcUserService service =
        new GoogleOidcUserService(
            delegate, loginService, Clock.fixed(authenticatedAt, ZoneOffset.UTC));

    OidcUser result = service.loadUser(request);

    ArgumentCaptor<GoogleIdentity> identityCaptor = ArgumentCaptor.forClass(GoogleIdentity.class);
    verify(loginService).authenticate(identityCaptor.capture(), eq(authenticatedAt));
    GoogleIdentity identity = identityCaptor.getValue();
    assertThat(identity.issuer()).isEqualTo("https://accounts.google.com");
    assertThat(identity.subject()).isEqualTo("google-subject");
    assertThat(identity.email()).isEqualTo("learner@example.com");
    assertThat(identity.displayName()).isEqualTo("Learner Name");
    assertThat(identity.avatarUrl()).isEqualTo("https://example.com/avatar.png");
    assertThat(result).isInstanceOf(ProvisionedOidcUser.class);
    assertThat(result.getAuthorities()).extracting(Object::toString).containsExactly("OIDC_USER");
  }

  @Test
  void rejectsAnUnverifiedEmailBeforeCreatingAnApplicationSession() throws Exception {
    OAuth2UserService<OidcUserRequest, OidcUser> delegate = mock();
    GoogleLoginService loginService = mock();
    OidcUserRequest request = mock();
    OidcUser googleUser = mock();

    when(delegate.loadUser(request)).thenReturn(googleUser);
    when(googleUser.getIssuer()).thenReturn(URI.create("https://accounts.google.com").toURL());
    when(googleUser.getSubject()).thenReturn("google-subject");
    when(googleUser.getEmail()).thenReturn("learner@example.com");
    when(googleUser.getEmailVerified()).thenReturn(false);
    when(googleUser.getFullName()).thenReturn("Learner Name");

    GoogleOidcUserService service =
        new GoogleOidcUserService(delegate, loginService, Clock.systemUTC());

    assertThatThrownBy(() -> service.loadUser(request))
        .isInstanceOf(OAuth2AuthenticationException.class)
        .hasMessageContaining("Google account could not be provisioned");
    verify(loginService, never()).authenticate(any(), any());
  }

  @Test
  void usesTheVerifiedEmailWhenGoogleDoesNotProvideAName() throws Exception {
    OAuth2UserService<OidcUserRequest, OidcUser> delegate = mock();
    GoogleLoginService loginService = mock();
    OidcUserRequest request = mock();
    OidcUser googleUser = mock();

    when(delegate.loadUser(request)).thenReturn(googleUser);
    when(googleUser.getIssuer()).thenReturn(URI.create("https://accounts.google.com").toURL());
    when(googleUser.getSubject()).thenReturn("google-subject");
    when(googleUser.getEmail()).thenReturn("learner@example.com");
    when(googleUser.getEmailVerified()).thenReturn(true);
    when(googleUser.getAuthorities()).thenReturn(List.of());
    when(loginService.authenticate(any(), any()))
        .thenReturn(new AuthenticatedUser(UUID.randomUUID(), AppUserStatus.PENDING));

    GoogleOidcUserService service =
        new GoogleOidcUserService(delegate, loginService, Clock.systemUTC());

    service.loadUser(request);

    ArgumentCaptor<GoogleIdentity> identityCaptor = ArgumentCaptor.forClass(GoogleIdentity.class);
    verify(loginService).authenticate(identityCaptor.capture(), any());
    assertThat(identityCaptor.getValue().displayName()).isEqualTo("learner@example.com");
  }

  @Test
  void translatesMissingRequiredClaimsIntoAnAuthenticationFailure() {
    OAuth2UserService<OidcUserRequest, OidcUser> delegate = mock();
    GoogleLoginService loginService = mock();
    OidcUserRequest request = mock();
    OidcUser googleUser = mock();
    when(delegate.loadUser(request)).thenReturn(googleUser);

    GoogleOidcUserService service =
        new GoogleOidcUserService(delegate, loginService, Clock.systemUTC());

    assertThatThrownBy(() -> service.loadUser(request))
        .isInstanceOf(OAuth2AuthenticationException.class)
        .hasMessageContaining("Google account could not be provisioned");
    verify(loginService, never()).authenticate(any(), any());
  }
}
