package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthenticationRequestGuardFilterTest {

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-09-14T10:00:00Z"), ZoneOffset.UTC);

  @Test
  void limitsRegistrationAttemptsPerClient() throws Exception {
    AuthenticationRequestGuardFilter filter = new AuthenticationRequestGuardFilter(FIXED_CLOCK);

    for (int attempt = 0; attempt < 10; attempt++) {
      MockHttpServletResponse response =
          invoke(filter, "/api/v1/auth/registrations", 100, "192.0.2.10");
      assertThat(response.getStatus()).isEqualTo(200);
    }

    MockHttpServletResponse limited =
        invoke(filter, "/api/v1/auth/registrations", 100, "192.0.2.10");
    assertThat(limited.getStatus()).isEqualTo(429);
    assertThat(limited.getHeader("Retry-After")).isEqualTo("3600");

    for (int attempt = 0; attempt < 200; attempt++) {
      invoke(filter, "/api/v1/auth/registrations", 100, "192.0.2.10");
    }
    assertThat(invoke(filter, "/api/v1/auth/registrations", 100, "192.0.2.11").getStatus())
        .isEqualTo(200);
  }

  @Test
  void rejectsOversizedAuthenticationBodiesBeforeParsingThem() throws Exception {
    AuthenticationRequestGuardFilter filter = new AuthenticationRequestGuardFilter(FIXED_CLOCK);

    MockHttpServletResponse response =
        invoke(filter, "/api/v1/auth/registrations", 16_385, "192.0.2.10");

    assertThat(response.getStatus()).isEqualTo(413);
  }

  @Test
  void rejectsAuthenticationBodiesWithoutAKnownLength() throws Exception {
    AuthenticationRequestGuardFilter filter = new AuthenticationRequestGuardFilter(FIXED_CLOCK);
    MockHttpServletRequest request =
        new MockHttpServletRequest("POST", "/api/v1/auth/registrations");
    request.setRemoteAddr("192.0.2.10");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getStatus()).isEqualTo(411);
  }

  @Test
  void limitsOneLoginIdentifierAcrossDifferentClients() throws Exception {
    AuthenticationRequestGuardFilter filter = new AuthenticationRequestGuardFilter(FIXED_CLOCK);
    for (int attempt = 0; attempt < 10; attempt++) {
      MockHttpServletRequest request = loginRequest("198.51.100." + attempt, "Target@Example.com");
      MockHttpServletResponse response = new MockHttpServletResponse();
      filter.doFilter(request, response, new MockFilterChain());
      assertThat(response.getStatus()).isEqualTo(200);
    }

    MockHttpServletRequest limitedRequest = loginRequest("203.0.113.20", "target@example.com");
    MockHttpServletResponse limitedResponse = new MockHttpServletResponse();
    filter.doFilter(limitedRequest, limitedResponse, new MockFilterChain());

    assertThat(limitedResponse.getStatus()).isEqualTo(429);
  }

  @Test
  void rejectsNewLimiterKeysAtTheConfiguredMemoryBound() throws Exception {
    AuthenticationRequestGuardFilter filter = new AuthenticationRequestGuardFilter(FIXED_CLOCK, 2);
    assertThat(invoke(filter, "/api/v1/auth/registrations", 100, "192.0.2.10").getStatus())
        .isEqualTo(200);

    assertThat(invoke(filter, "/api/v1/auth/registrations", 100, "192.0.2.11").getStatus())
        .isEqualTo(429);
  }

  private MockHttpServletRequest loginRequest(String remoteAddress, String identifier) {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
    request.setRemoteAddr(remoteAddress);
    request.setContentType("application/x-www-form-urlencoded");
    request.setContent(("identifier=" + identifier + "&password=anything").getBytes());
    request.addParameter("identifier", identifier);
    return request;
  }

  private MockHttpServletResponse invoke(
      AuthenticationRequestGuardFilter filter, String path, int contentLength, String remoteAddress)
      throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
    request.setRemoteAddr(remoteAddress);
    request.setContent(new byte[contentLength]);
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(request, response, new MockFilterChain());
    return response;
  }
}
