package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@Import(JdbcSessionPersistenceApplicationTest.SessionTestController.class)
class JdbcSessionPersistenceApplicationTest {

  private static final UUID USER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final JdbcTemplate jdbcTemplate;
  private final JdbcIndexedSessionRepository sessionRepository;
  private final MockMvc mockMvc;

  @Autowired
  JdbcSessionPersistenceApplicationTest(
      JdbcTemplate jdbcTemplate,
      JdbcIndexedSessionRepository sessionRepository,
      WebApplicationContext applicationContext,
      @Qualifier("springSessionRepositoryFilter") Filter sessionRepositoryFilter) {
    this.jdbcTemplate = jdbcTemplate;
    this.sessionRepository = sessionRepository;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext)
            .addFilters(sessionRepositoryFilter)
            .build();
  }

  @Test
  void persistsSessionAndAttributesInPostgreSql() throws Exception {
    Cookie sessionCookie =
        mockMvc
            .perform(get("/api/v1/public/session-test").param("value", "stored-value"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getCookie("SESSION");

    assertThat(sessionCookie).isNotNull();
    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isOne();
    assertThat(
            jdbcTemplate.queryForObject(
                "select max_inactive_interval from spring_session", Integer.class))
        .isEqualTo(1800);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from spring_session_attributes", Integer.class))
        .isEqualTo(2);
    mockMvc
        .perform(get("/api/v1/public/session-test").cookie(sessionCookie))
        .andExpect(status().isOk())
        .andExpect(content().string("stored-value"));
    mockMvc
        .perform(get("/api/v1/public/session-test/authentication").cookie(sessionCookie))
        .andExpect(status().isOk())
        .andExpect(content().string(USER_ID.toString()));

    mockMvc
        .perform(get("/api/v1/public/session-test/delete").cookie(sessionCookie))
        .andExpect(status().isOk());

    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isZero();
    sessionRepository.cleanUpExpiredSessions();
  }

  @RestController
  static class SessionTestController {

    @GetMapping("/api/v1/public/session-test")
    String session(HttpSession session, @RequestParam(required = false) String value) {
      if (value != null) {
        session.setAttribute("test-attribute", value);
        session.setAttribute(
            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext());
      }
      return (String) session.getAttribute("test-attribute");
    }

    @GetMapping("/api/v1/public/session-test/authentication")
    String authentication(HttpSession session) {
      SecurityContext securityContext =
          (SecurityContext)
              session.getAttribute(
                  HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
      ProvisionedOidcUser principal =
          (ProvisionedOidcUser) securityContext.getAuthentication().getPrincipal();
      return principal.authenticatedUser().id().toString();
    }

    @GetMapping("/api/v1/public/session-test/delete")
    void delete(HttpSession session) {
      session.invalidate();
    }

    private static SecurityContext securityContext() {
      OidcIdToken idToken =
          OidcIdToken.withTokenValue("test-id-token")
              .issuedAt(Instant.parse("2026-09-02T10:00:00Z"))
              .expiresAt(Instant.parse("2026-09-02T11:00:00Z"))
              .subject("test-subject")
              .build();
      DefaultOidcUser delegate = new DefaultOidcUser(List.of(), idToken);
      ProvisionedOidcUser principal =
          new ProvisionedOidcUser(delegate, new AuthenticatedUser(USER_ID, AppUserStatus.ACTIVE));
      OAuth2AuthenticationToken authentication =
          new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
      return new SecurityContextImpl(authentication);
    }
  }
}
