package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.shared.observability.HttpRequestObservabilityFilter;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.session.security.web.authentication.SpringSessionRememberMeServices;

@ExtendWith(OutputCaptureExtension.class)
class GoogleLoginHandlerTest {

  private final GoogleLoginHandler handler =
      new GoogleLoginHandler(
          URI.create("http://127.0.0.1:5173"), new RememberMeSessionManager(Duration.ofDays(30)));

  @Test
  void redirectsActiveUsersToTheApplicationAndLogsTheOutcome(CapturedOutput output)
      throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpRequestObservabilityFilter.REQUEST_ID_HEADER, "login-success-123");
    MockHttpServletResponse response = new MockHttpServletResponse();

    new HttpRequestObservabilityFilter()
        .doFilter(
            request,
            response,
            (servletRequest, servletResponse) ->
                handler.onAuthenticationSuccess(
                    request, response, authenticationFor(AppUserStatus.ACTIVE)));

    assertThat(response.getHeader("Location")).isEqualTo("http://127.0.0.1:5173/");
    assertThat(output)
        .contains("event=google_login_succeeded")
        .contains("requestId=login-success-123")
        .contains("accountStatus=ACTIVE");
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
  void makesTheSessionPersistentOnlyAfterSuccessfulAuthentication() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpSession session = new MockHttpSession();
    session.setAttribute(RememberMeSessionManager.REMEMBER_ME_SESSION_ATTRIBUTE, Boolean.TRUE);
    request.setSession(session);

    handler.onAuthenticationSuccess(
        request, new MockHttpServletResponse(), authenticationFor(AppUserStatus.ACTIVE));

    assertThat(session.getMaxInactiveInterval()).isEqualTo((int) Duration.ofDays(30).toSeconds());
    assertThat(session.getAttribute(RememberMeSessionManager.REMEMBER_ME_SESSION_ATTRIBUTE))
        .isNull();
    assertThat(request.getAttribute(SpringSessionRememberMeServices.REMEMBER_ME_LOGIN_ATTR))
        .isEqualTo(Boolean.TRUE);
  }

  @Test
  void redirectsAuthenticationFailuresAndLogsOnlySafeDiagnostics(CapturedOutput output)
      throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpRequestObservabilityFilter.REQUEST_ID_HEADER, "login-failure-123");
    MockHttpServletResponse response = new MockHttpServletResponse();
    OAuth2AuthenticationException failure =
        new OAuth2AuthenticationException(
            new OAuth2Error("invalid_request", "secret provider description", null));

    new HttpRequestObservabilityFilter()
        .doFilter(
            request,
            response,
            (servletRequest, servletResponse) ->
                handler.onAuthenticationFailure(request, response, failure));

    assertThat(response.getStatus()).isEqualTo(303);
    assertThat(response.getHeader("Location")).isEqualTo("http://127.0.0.1:5173/login-error");
    assertThat(output)
        .contains("event=google_login_failed")
        .contains("requestId=login-failure-123")
        .contains("oauthErrorCode=invalid_request")
        .contains("failureType=OAuth2AuthenticationException")
        .doesNotContain("secret provider description");
  }

  @Test
  void replacesAnUnknownProviderErrorCodeInTheLog(CapturedOutput output) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    OAuth2AuthenticationException failure =
        new OAuth2AuthenticationException(new OAuth2Error("authorization-code-like-secret"));

    new HttpRequestObservabilityFilter()
        .doFilter(
            request,
            response,
            (servletRequest, servletResponse) ->
                handler.onAuthenticationFailure(request, response, failure));

    assertThat(output)
        .contains("event=google_login_failed")
        .contains("oauthErrorCode=unknown")
        .doesNotContain("authorization-code-like-secret");
  }

  private TestingAuthenticationToken authenticationFor(AppUserStatus status) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal =
        new ProvisionedOidcUser(delegate, new AuthenticatedUser(UUID.randomUUID(), status));
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
