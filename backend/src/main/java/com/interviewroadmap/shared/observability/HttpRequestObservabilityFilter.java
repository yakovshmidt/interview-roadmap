package com.interviewroadmap.shared.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

public final class HttpRequestObservabilityFilter extends OncePerRequestFilter {

  public static final String REQUEST_ID_HEADER = "X-Request-ID";
  private static final String REQUEST_ID_ATTRIBUTE =
      HttpRequestObservabilityFilter.class.getName() + ".requestId";
  private static final Logger LOGGER =
      LoggerFactory.getLogger(HttpRequestObservabilityFilter.class);
  private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String requestId = requestId(request.getHeader(REQUEST_ID_HEADER));
    request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId);
    response.setHeader(REQUEST_ID_HEADER, requestId);
    long startedAt = System.nanoTime();
    boolean failedWithException = false;

    try (MDC.MDCCloseable ignored = MDC.putCloseable("requestId", requestId)) {
      try {
        filterChain.doFilter(request, response);
      } catch (IOException | ServletException | RuntimeException exception) {
        failedWithException = true;
        logFailure(request, requestId, 500, startedAt, exception.getClass().getSimpleName());
        if (!writeInternalServerError(response, requestId)) {
          throw new ServletException("Unable to complete failed HTTP response");
        }
      } finally {
        if (!failedWithException && response.getStatus() >= 500) {
          logFailure(request, requestId, response.getStatus(), startedAt, "none");
        }
      }
    }
  }

  private static boolean writeInternalServerError(HttpServletResponse response, String requestId) {
    if (response.isCommitted()) {
      return false;
    }
    try {
      response.resetBuffer();
      response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
      response.setCharacterEncoding(StandardCharsets.UTF_8.name());
      response.setContentType("application/problem+json");
      response
          .getWriter()
          .write(
              "{\"type\":\"about:blank\",\"title\":\"Internal server error\",\"status\":500,"
                  + "\"code\":\"internal_error\",\"requestId\":\""
                  + requestId
                  + "\"}");
      return true;
    } catch (IOException | RuntimeException writeFailure) {
      LOGGER.error(
          "event=http_error_response_write_failed requestId={} failureType={}",
          requestId,
          writeFailure.getClass().getSimpleName());
      return false;
    }
  }

  public static String currentRequestId(HttpServletRequest request) {
    Object requestId = request.getAttribute(REQUEST_ID_ATTRIBUTE);
    return requestId instanceof String value ? value : "unavailable";
  }

  private static String requestId(@Nullable String candidate) {
    return candidate != null && SAFE_REQUEST_ID.matcher(candidate).matches()
        ? candidate
        : UUID.randomUUID().toString();
  }

  private static void logFailure(
      HttpServletRequest request,
      String requestId,
      int status,
      long startedAt,
      String exceptionType) {
    LOGGER.error(
        "event=http_request_failed requestId={} method={} path={} status={} durationMs={} exceptionType={}",
        requestId,
        request.getMethod(),
        requestPath(request),
        status,
        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt),
        exceptionType);
  }

  private static String requestPath(HttpServletRequest request) {
    Object matchedPattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
    return matchedPattern instanceof String value ? value : "unmatched";
  }
}
