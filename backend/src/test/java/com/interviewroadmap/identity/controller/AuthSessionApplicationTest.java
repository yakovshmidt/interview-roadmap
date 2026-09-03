package com.interviewroadmap.identity.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.GoogleLoginService;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(
    properties = {
      "GOOGLE_CLIENT_ID=test-client-id",
      "GOOGLE_CLIENT_SECRET=test-client-secret",
      "FRONTEND_BASE_URL=http://127.0.0.1:5173"
    })
@ActiveProfiles("oauth")
@Import(AuthSessionApplicationTest.SessionAuthenticationTestController.class)
class AuthSessionApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final GoogleLoginService googleLoginService;
  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Autowired
  AuthSessionApplicationTest(
      GoogleLoginService googleLoginService,
      JdbcTemplate jdbcTemplate,
      WebApplicationContext applicationContext,
      @Qualifier("springSessionRepositoryFilter") Filter sessionRepositoryFilter) {
    this.googleLoginService = googleLoginService;
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext)
            .addFilters(sessionRepositoryFilter)
            .apply(springSecurity())
            .build();
  }

  @BeforeEach
  void deleteSessions() {
    jdbcTemplate.update("delete from spring_session");
  }

  @Test
  void returnsAnonymousSessionWithoutCreatingOne() throws Exception {
    mockMvc
        .perform(get("/api/v1/auth/session"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authenticated").value(false))
        .andExpect(jsonPath("$.userId").isEmpty())
        .andExpect(jsonPath("$.status").isEmpty())
        .andExpect(jsonPath("$.administrator").value(false));

    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isZero();
  }

  @Test
  void rejectsAnonymousCsrfBootstrapWithoutCreatingASession() throws Exception {
    mockMvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isUnauthorized());

    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isZero();
  }

  @Test
  void returnsCurrentDatabaseStatusForAuthenticatedSession() throws Exception {
    AuthenticatedUser user = register("session-status-subject", "status@example.com");
    Cookie sessionCookie = authenticatedSession(user);

    mockMvc
        .perform(get("/api/v1/auth/session").cookie(sessionCookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authenticated").value(true))
        .andExpect(jsonPath("$.userId").value(user.id().toString()))
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.administrator").value(false));

    jdbcTemplate.update("update app_user set status = 'ACTIVE' where id = ?", user.id());

    mockMvc
        .perform(get("/api/v1/auth/session").cookie(sessionCookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ACTIVE"))
        .andExpect(jsonPath("$.administrator").value(false));

    jdbcTemplate.update("insert into user_role (user_id, role) values (?, 'ADMIN')", user.id());

    mockMvc
        .perform(get("/api/v1/auth/session").cookie(sessionCookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.administrator").value(true));
  }

  @Test
  void rejectsLogoutWithoutCsrfToken() throws Exception {
    AuthenticatedUser user = register("missing-csrf-subject", "missing-csrf@example.com");
    Cookie sessionCookie = authenticatedSession(user);

    mockMvc
        .perform(post("/api/v1/auth/logout").cookie(sessionCookie))
        .andExpect(status().isForbidden());

    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isOne();
  }

  @Test
  void returnsCsrfTokenAndDeletesTheSessionOnLogout() throws Exception {
    AuthenticatedUser user = register("logout-subject", "logout@example.com");
    Cookie sessionCookie = authenticatedSession(user);
    MvcResult csrfResult =
        mockMvc
            .perform(get("/api/v1/auth/csrf").cookie(sessionCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.headerName").isNotEmpty())
            .andExpect(jsonPath("$.parameterName").isNotEmpty())
            .andReturn();
    JsonNode csrf = objectMapper.readTree(csrfResult.getResponse().getContentAsByteArray());

    MvcResult logoutResult =
        mockMvc
            .perform(
                post("/api/v1/auth/logout")
                    .cookie(sessionCookie)
                    .header(csrf.get("headerName").asText(), csrf.get("token").asText()))
            .andExpect(status().isNoContent())
            .andReturn();

    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isZero();
    assertThat(logoutResult.getResponse().getCookie("SESSION"))
        .isNotNull()
        .extracting(Cookie::getMaxAge)
        .isEqualTo(0);
  }

  private AuthenticatedUser register(String subject, String email) {
    GoogleIdentity identity =
        GoogleIdentity.verified(
            "https://accounts.google.com", subject, email, true, "Session learner", null);
    return googleLoginService.authenticate(identity, Instant.parse("2026-09-02T10:00:00Z"));
  }

  private Cookie authenticatedSession(AuthenticatedUser user) throws Exception {
    Cookie sessionCookie =
        mockMvc
            .perform(
                get("/api/v1/public/authenticate-test")
                    .param("userId", user.id().toString())
                    .param("status", user.status().name()))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getCookie("SESSION");
    assertThat(sessionCookie).isNotNull();
    return sessionCookie;
  }

  @RestController
  static class SessionAuthenticationTestController {

    @GetMapping("/api/v1/public/authenticate-test")
    void authenticate(
        HttpSession session, @RequestParam UUID userId, @RequestParam AppUserStatus status) {
      OidcIdToken idToken =
          OidcIdToken.withTokenValue("test-id-token")
              .issuedAt(Instant.parse("2026-09-02T10:00:00Z"))
              .expiresAt(Instant.parse("2026-09-02T11:00:00Z"))
              .subject("test-subject")
              .build();
      ProvisionedOidcUser principal =
          new ProvisionedOidcUser(
              new DefaultOidcUser(List.of(), idToken), new AuthenticatedUser(userId, status));
      OAuth2AuthenticationToken authentication =
          new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
      session.setAttribute(
          HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
          new SecurityContextImpl(authentication));
    }
  }
}
