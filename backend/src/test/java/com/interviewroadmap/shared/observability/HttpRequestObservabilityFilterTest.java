package com.interviewroadmap.shared.observability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

@ExtendWith(OutputCaptureExtension.class)
class HttpRequestObservabilityFilterTest {

  private final HttpRequestObservabilityFilter filter = new HttpRequestObservabilityFilter();

  @Test
  void preservesASafeClientRequestId() throws ServletException, IOException {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/example");
    request.addHeader(HttpRequestObservabilityFilter.REQUEST_ID_HEADER, "client-request-123");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(
        request, response, (ignoredRequest, ignoredResponse) -> response.setStatus(204));

    assertThat(response.getHeader(HttpRequestObservabilityFilter.REQUEST_ID_HEADER))
        .isEqualTo("client-request-123");
    assertThat(HttpRequestObservabilityFilter.currentRequestId(request))
        .isEqualTo("client-request-123");
    assertThat(MDC.get("requestId")).isNull();
  }

  @Test
  void replacesAnUnsafeClientRequestId() throws ServletException, IOException {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/example");
    request.addHeader(
        HttpRequestObservabilityFilter.REQUEST_ID_HEADER, "unsafe\nrequest-id-with-log-injection");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(
        request, response, (ignoredRequest, ignoredResponse) -> response.setStatus(204));

    String requestId = response.getHeader(HttpRequestObservabilityFilter.REQUEST_ID_HEADER);
    assertThat(requestId).isNotNull();
    assertThatCodeIsUuid(requestId);
  }

  @Test
  void logsServerFailuresWithoutTheQueryString(CapturedOutput output)
      throws ServletException, IOException {
    MockHttpServletRequest request =
        new MockHttpServletRequest("GET", "/api/v1/example/secret-path-value");
    request.setQueryString("token=must-not-be-logged");
    request.setAttribute(
        HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/example/{exampleId}");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(
        request, response, (ignoredRequest, ignoredResponse) -> response.setStatus(503));

    assertThat(output)
        .contains("event=http_request_failed")
        .contains("method=GET")
        .contains("path=/api/v1/example/{exampleId}")
        .contains("status=503")
        .contains("exceptionType=none")
        .doesNotContain("must-not-be-logged")
        .doesNotContain("secret-path-value");
  }

  @Test
  void reportsACommittedResponseFailureWithoutPropagatingSensitiveDetails(CapturedOutput output)
      throws IOException {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/example");
    MockHttpServletResponse response = new MockHttpServletResponse();

    assertThatThrownBy(
            () ->
                filter.doFilter(
                    request,
                    response,
                    (ignoredRequest, ignoredResponse) -> {
                      response.flushBuffer();
                      throw new ServletException("secret@example.com secret-token-value");
                    }))
        .isInstanceOf(ServletException.class)
        .hasMessage("Unable to complete failed HTTP response")
        .hasNoCause();
    assertThat(output)
        .contains("event=http_request_failed")
        .contains("exceptionType=ServletException")
        .doesNotContain("secret@example.com")
        .doesNotContain("secret-token-value");
  }

  private static void assertThatCodeIsUuid(String requestId) {
    assertThat(UUID.fromString(requestId).toString()).isEqualTo(requestId);
  }
}
