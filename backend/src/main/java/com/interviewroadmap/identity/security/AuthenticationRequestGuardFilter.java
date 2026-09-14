package com.interviewroadmap.identity.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/** Small-instance protection for the public authentication endpoints. */
public final class AuthenticationRequestGuardFilter extends OncePerRequestFilter {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(AuthenticationRequestGuardFilter.class);
  private static final long MAX_REQUEST_BYTES = 16 * 1024;
  private static final int DEFAULT_MAX_TRACKED_KEYS = 10_000;

  private final Clock clock;
  private final byte[] identifierKey = new byte[32];
  private final Map<String, Window> windows = new HashMap<>();
  private final int maxTrackedKeys;
  private long nextCleanupAt;

  public AuthenticationRequestGuardFilter(Clock clock) {
    this(clock, DEFAULT_MAX_TRACKED_KEYS);
  }

  AuthenticationRequestGuardFilter(Clock clock, int maxTrackedKeys) {
    this.clock = clock;
    this.maxTrackedKeys = maxTrackedKeys;
    new SecureRandom().nextBytes(identifierKey);
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    return !("/api/v1/auth/csrf".equals(path)
        || "/api/v1/auth/login".equals(path)
        || "/api/v1/auth/registrations".equals(path));
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    long contentLength = request.getContentLengthLong();
    if (isAuthenticationMutation(request) && contentLength < 0) {
      response.setStatus(HttpStatus.LENGTH_REQUIRED.value());
      return;
    }
    if (contentLength > MAX_REQUEST_BYTES) {
      response.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
      return;
    }

    Limit limit = limitFor(request);
    long now = clock.millis();
    String endpointKey = request.getMethod() + ":" + request.getRequestURI();
    boolean clientAllowed =
        acquire(
            "client:" + endpointKey + ":" + request.getRemoteAddr(),
            limit.clientLimit(),
            limit.window(),
            now);
    boolean identifierAllowed =
        clientAllowed && acquireIdentifier(request, endpointKey, limit, now);
    boolean globalAllowed =
        identifierAllowed
            && acquire("global:" + endpointKey, limit.globalLimit(), limit.window(), now);
    if (!clientAllowed || !identifierAllowed || !globalAllowed) {
      response.setHeader("Retry-After", Long.toString(Math.max(1, limit.window().toSeconds())));
      LOGGER.warn("Authentication request rate limit reached for endpoint={}", endpointKey);
      response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
      return;
    }

    filterChain.doFilter(request, response);
  }

  private boolean acquireIdentifier(
      HttpServletRequest request, String endpointKey, Limit limit, long now) {
    if (limit.identifierLimit() == 0) {
      return true;
    }
    String identifier = request.getParameter("identifier");
    if (identifier == null || identifier.isBlank()) {
      return true;
    }
    String normalized = identifier.strip().toLowerCase(Locale.ROOT);
    MessageDigest digest;
    try {
      digest = MessageDigest.getInstance("SHA-256");
    } catch (java.security.NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is unavailable", exception);
    }
    digest.update(identifierKey);
    String opaqueIdentifier =
        HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
    return acquire(
        "identifier:" + endpointKey + ":" + opaqueIdentifier,
        limit.identifierLimit(),
        limit.window(),
        now);
  }

  private static boolean isAuthenticationMutation(HttpServletRequest request) {
    return "POST".equals(request.getMethod())
        && ("/api/v1/auth/login".equals(request.getRequestURI())
            || "/api/v1/auth/registrations".equals(request.getRequestURI()));
  }

  private synchronized boolean acquire(String key, int limit, Duration duration, long now) {
    if (!windows.containsKey(key) && windows.size() >= maxTrackedKeys) {
      if (now >= nextCleanupAt) {
        windows.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        nextCleanupAt =
            windows.values().stream()
                .mapToLong(Window::expiresAt)
                .min()
                .orElse(now + duration.toMillis());
      }
      if (windows.size() >= maxTrackedKeys) {
        return false;
      }
    }
    boolean[] allowed = {false};
    windows.compute(
        key,
        (ignored, current) -> {
          Window window =
              current == null || current.expiresAt() <= now
                  ? new Window(0, now + duration.toMillis())
                  : current;
          if (nextCleanupAt == 0 || window.expiresAt() < nextCleanupAt) {
            nextCleanupAt = window.expiresAt();
          }
          allowed[0] = window.count() < limit;
          return allowed[0] ? new Window(window.count() + 1, window.expiresAt()) : window;
        });
    return allowed[0];
  }

  private static Limit limitFor(HttpServletRequest request) {
    if ("/api/v1/auth/registrations".equals(request.getRequestURI())) {
      return new Limit(200, 10, 0, Duration.ofHours(1));
    }
    if ("/api/v1/auth/login".equals(request.getRequestURI())) {
      return new Limit(1_000, 30, 10, Duration.ofMinutes(5));
    }
    return new Limit(2_000, 120, 0, Duration.ofMinutes(1));
  }

  private record Limit(int globalLimit, int clientLimit, int identifierLimit, Duration window) {}

  private record Window(int count, long expiresAt) {}
}
