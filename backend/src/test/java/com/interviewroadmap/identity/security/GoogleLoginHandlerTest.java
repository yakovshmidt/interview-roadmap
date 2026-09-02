package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

class GoogleLoginHandlerTest {

  private final GoogleLoginHandler handler =
      new GoogleLoginHandler(URI.create("http://127.0.0.1:5173"));

  @Test
  void redirectsPendingUsersToTheApprovalPage() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onAuthenticationSuccess(
        new MockHttpServletRequest(), response, authenticationFor(AppUserStatus.PENDING));

    assertThat(response.getStatus()).isEqualTo(303);
    assertThat(response.getHeader("Location")).isEqualTo("http://127.0.0.1:5173/pending");
  }

  @Test
  void redirectsActiveUsersToTheApplication() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onAuthenticationSuccess(
        new MockHttpServletRequest(), response, authenticationFor(AppUserStatus.ACTIVE));

    assertThat(response.getHeader("Location")).isEqualTo("http://127.0.0.1:5173/");
  }

  @Test
  void redirectsRejectedUsersAwayFromTheLearningArea() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onAuthenticationSuccess(
        new MockHttpServletRequest(), response, authenticationFor(AppUserStatus.REJECTED));

    assertThat(response.getHeader("Location"))
        .isEqualTo("http://127.0.0.1:5173/access-unavailable");
  }

  @Test
  void redirectsSuspendedUsersAwayFromTheLearningArea() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onAuthenticationSuccess(
        new MockHttpServletRequest(), response, authenticationFor(AppUserStatus.SUSPENDED));

    assertThat(response.getHeader("Location"))
        .isEqualTo("http://127.0.0.1:5173/access-unavailable");
  }

  @Test
  void redirectsAuthenticationFailuresWithoutExposingTheirDetails() {
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onAuthenticationFailure(
        new MockHttpServletRequest(),
        response,
        new OAuth2AuthenticationException(new OAuth2Error("sensitive-provider-error")));

    assertThat(response.getStatus()).isEqualTo(303);
    assertThat(response.getHeader("Location")).isEqualTo("http://127.0.0.1:5173/login-error");
  }

  private TestingAuthenticationToken authenticationFor(AppUserStatus status) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal =
        new ProvisionedOidcUser(delegate, new AuthenticatedUser(UUID.randomUUID(), status));
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
