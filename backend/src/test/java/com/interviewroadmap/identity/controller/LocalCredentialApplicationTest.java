package com.interviewroadmap.identity.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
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

  @Autowired
  LocalCredentialApplicationTest(
      JdbcTemplate jdbcTemplate,
      PasswordEncoder passwordEncoder,
      WebApplicationContext applicationContext,
      @Qualifier("springSessionRepositoryFilter") Filter sessionRepositoryFilter) {
    this.jdbcTemplate = jdbcTemplate;
    this.passwordEncoder = passwordEncoder;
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

    MvcResult login =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .cookie(csrf.cookie())
                    .header(csrf.headerName(), csrf.token())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .param("identifier", username.toUpperCase())
                    .param("password", password))
            .andExpect(status().isNoContent())
            .andReturn();

    Cookie authenticatedSession = login.getResponse().getCookie("SESSION");
    assertThat(authenticatedSession).isNotNull();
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
                    .param("identifier", email.toUpperCase())
                    .param("password", password)
                    .param("remember-me", "true"))
            .andExpect(status().isNoContent())
            .andReturn();

    Cookie rememberedSession = login.getResponse().getCookie("SESSION");
    assertThat(rememberedSession).isNotNull();
    assertThat(rememberedSession.getMaxAge()).isPositive();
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
            .param("identifier", identifier)
            .param("password", password));
  }

  private CsrfSession csrfSession() throws Exception {
    MvcResult result =
        mockMvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
    Cookie cookie = result.getResponse().getCookie("SESSION");
    assertThat(cookie).isNotNull();
    JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
    return new CsrfSession(cookie, body.get("headerName").asText(), body.get("token").asText());
  }

  private record RegistrationRequest(String username, String email, String password) {}

  private record CsrfSession(Cookie cookie, String headerName, String token) {}
}
