package com.interviewroadmap.identity.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.service.GoogleLoginService;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class LocalCredentialApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final PasswordEncoder passwordEncoder;
  private final GoogleLoginService googleLoginService;

  @Autowired
  LocalCredentialApplicationTest(
      JdbcTemplate jdbcTemplate,
      PasswordEncoder passwordEncoder,
      GoogleLoginService googleLoginService,
      WebApplicationContext applicationContext,
      @Qualifier("springSessionRepositoryFilter") Filter sessionRepositoryFilter) {
    this.jdbcTemplate = jdbcTemplate;
    this.passwordEncoder = passwordEncoder;
    this.googleLoginService = googleLoginService;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext)
            .addFilters(sessionRepositoryFilter)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
  }

  @Test
  void registersWithAHashAndSignsInByUsername() throws Exception {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    String username = "learner." + suffix;
    String email = username + "@example.com";
    String password = "correct-horse-" + suffix;
    CsrfSession csrf = csrfSession();

    register(csrf, username, email, password).andExpect(status().isCreated());

    String storedHash =
        jdbcTemplate.queryForObject(
            "select password_hash from local_credential where username = ?",
            String.class,
            username);
    assertThat(storedHash).isNotEqualTo(password);
    assertThat(passwordEncoder.matches(password, storedHash)).isTrue();
    assertThat(
            jdbcTemplate.queryForObject(
                "select last_login_at from app_user where email = ?", Instant.class, email))
        .isNull();

    MvcResult login =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .cookie(csrf.cookie())
                    .header(csrf.headerName(), csrf.token())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .content(formBody(username.toUpperCase(), password, false)))
            .andExpect(status().isNoContent())
            .andReturn();

    Cookie authenticatedSession = login.getResponse().getCookie("SESSION");
    assertThat(authenticatedSession).isNotNull();
    assertThat(
            jdbcTemplate.queryForObject(
                "select last_login_at from app_user where email = ?", Instant.class, email))
        .isNotNull();
    mockMvc
        .perform(get("/api/v1/auth/session").cookie(authenticatedSession))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authenticated").value(true))
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  @Test
  void signsInByNormalizedEmailAndPersistsRememberedSession() throws Exception {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    String username = "remember." + suffix;
    String email = username + "@example.com";
    String password = "remember-this-" + suffix;
    CsrfSession csrf = csrfSession();
    register(csrf, username, email, password).andExpect(status().isCreated());

    MvcResult login =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .cookie(csrf.cookie())
                    .header(csrf.headerName(), csrf.token())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .content(formBody(email.toUpperCase(), password, true)))
            .andExpect(status().isNoContent())
            .andReturn();

    Cookie rememberedSession = login.getResponse().getCookie("SESSION");
    assertThat(rememberedSession).isNotNull();
    assertThat(rememberedSession.getMaxAge()).isPositive();
  }

  @Test
  void unverifiedLocalEmailCannotBlockVerifiedGoogleRegistration() throws Exception {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    String email = "shared." + suffix + "@example.com";
    CsrfSession csrf = csrfSession();
    register(csrf, "local." + suffix, email, "local-password-" + suffix)
        .andExpect(status().isCreated());

    var googleUser =
        googleLoginService.authenticate(
            GoogleIdentity.verified(
                "https://accounts.google.com",
                "shared-email-subject-" + suffix,
                email,
                true,
                "Verified Google user",
                null),
            Instant.parse("2026-09-14T10:00:00Z"));

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from app_user where email = ?", Integer.class, email))
        .isEqualTo(2);
    assertThat(
            jdbcTemplate.queryForObject(
                "select email_verified from app_user where id = ?", Boolean.class, googleUser.id()))
        .isTrue();
  }

  @Test
  void rejectsDuplicateUsernameOrEmailWithoutCreatingAnotherUser() throws Exception {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    String username = "duplicate." + suffix;
    String email = username + "@example.com";
    CsrfSession csrf = csrfSession();
    register(csrf, username, email, "first-password-" + suffix).andExpect(status().isCreated());

    register(csrf, username.toUpperCase(), "other-" + email, "second-password-" + suffix)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("credentials_unavailable"));
    register(csrf, "other." + suffix, email.toUpperCase(), "third-password-" + suffix)
        .andExpect(status().isConflict());

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from local_credential where username = ?",
                Integer.class,
                username))
        .isOne();
  }

  @Test
  void returnsTheSameGenericFailureForUnknownUserAndWrongPassword() throws Exception {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    String username = "failure." + suffix;
    String email = username + "@example.com";
    String password = "valid-password-" + suffix;
    CsrfSession csrf = csrfSession();
    register(csrf, username, email, password).andExpect(status().isCreated());

    login(csrf, username, "wrong-password").andExpect(status().isUnauthorized());
    login(csrf, "unknown." + suffix, "wrong-password").andExpect(status().isUnauthorized());
  }

  @Test
  void requiresCsrfAndValidRegistrationFields() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/registrations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"username":"valid-user","email":"valid@example.com","password":"long-enough-password"}
                    """))
        .andExpect(status().isForbidden());

    CsrfSession csrf = csrfSession();
    register(csrf, "x", "not-an-email", "short").andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/api/v1/auth/registrations")
                .cookie(csrf.cookie())
                .header(csrf.headerName(), csrf.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsBytes(
                        new RegistrationRequest(
                            "valid-user",
                            "valid@example.com",
                            "long-enough-password",
                            "different-password"))))
        .andExpect(status().isBadRequest());
  }

  private org.springframework.test.web.servlet.ResultActions register(
      CsrfSession csrf, String username, String email, String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/auth/registrations")
            .cookie(csrf.cookie())
            .header(csrf.headerName(), csrf.token())
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                objectMapper.writeValueAsBytes(
                    new RegistrationRequest(username, email, password))));
  }

  private org.springframework.test.web.servlet.ResultActions login(
      CsrfSession csrf, String identifier, String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/auth/login")
            .cookie(csrf.cookie())
            .header(csrf.headerName(), csrf.token())
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .content(formBody(identifier, password, false)));
  }

  private String formBody(String identifier, String password, boolean rememberMe) {
    String body =
        "identifier="
            + URLEncoder.encode(identifier, StandardCharsets.UTF_8)
            + "&password="
            + URLEncoder.encode(password, StandardCharsets.UTF_8);
    return rememberMe ? body + "&remember-me=true" : body;
  }

  private CsrfSession csrfSession() throws Exception {
    MvcResult result =
        mockMvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
    Cookie cookie = result.getResponse().getCookie("SESSION");
    if (cookie == null) {
      cookie = result.getResponse().getCookie("XSRF-TOKEN");
    }
    assertThat(cookie).isNotNull();
    JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
    return new CsrfSession(cookie, body.get("headerName").asText(), body.get("token").asText());
  }

  private record RegistrationRequest(
      String username, String email, String password, String confirmPassword) {

    RegistrationRequest(String username, String email, String password) {
      this(username, email, password, password);
    }
  }

  private record CsrfSession(Cookie cookie, String headerName, String token) {}
}
