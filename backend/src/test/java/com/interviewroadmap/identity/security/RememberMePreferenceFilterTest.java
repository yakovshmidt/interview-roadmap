package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

class RememberMePreferenceFilterTest {

  private final RememberMePreferenceFilter filter =
      new RememberMePreferenceFilter(
          new RememberMeSessionManager(Duration.ofDays(30)), URI.create("http://127.0.0.1:5173"));

  @Test
  void redirectsToTheCanonicalFrontendOriginBeforeCreatingAnOAuthSession() throws Exception {
    MockHttpServletRequest request = googleAuthorizationRequest();
    request.setServerName("localhost");
    request.addParameter("remember-me", "true");
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(303);
    assertThat(response.getHeader("Location"))
        .isEqualTo("http://127.0.0.1:5173/oauth2/authorization/google?remember-me=true");
    assertThat(request.getSession(false)).isNull();
    assertThat(chain.getRequest()).isNull();
  }

  @Test
  void carriesTheChoiceInTheShortLivedOAuthSession() throws Exception {
    MockHttpServletRequest request = googleAuthorizationRequest();
    request.addParameter("remember-me", "true");

    filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

    MockHttpSession session = (MockHttpSession) request.getSession(false);
    assertThat(session).isNotNull();
    assertThat(session.getAttribute(RememberMeSessionManager.REMEMBER_ME_SESSION_ATTRIBUTE))
        .isEqualTo(Boolean.TRUE);
    assertThat(session.getMaxInactiveInterval())
        .isNotEqualTo((int) Duration.ofDays(30).toSeconds());
  }

  @Test
  void clearsAnEarlierChoiceWhenRememberMeIsNotSelected() throws Exception {
    MockHttpServletRequest request = googleAuthorizationRequest();
    MockHttpSession session = new MockHttpSession();
    session.setAttribute(RememberMeSessionManager.REMEMBER_ME_SESSION_ATTRIBUTE, Boolean.TRUE);
    request.setSession(session);

    filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

    assertThat(session.getAttribute(RememberMeSessionManager.REMEMBER_ME_SESSION_ATTRIBUTE))
        .isNull();
  }

  private static MockHttpServletRequest googleAuthorizationRequest() {
    MockHttpServletRequest request =
        new MockHttpServletRequest("GET", "/oauth2/authorization/google");
    request.setServletPath("/oauth2/authorization/google");
    request.setScheme("http");
    request.setServerName("127.0.0.1");
    request.setServerPort(5173);
    return request;
  }
}
