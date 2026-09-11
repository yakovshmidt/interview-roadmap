package com.interviewroadmap.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
@Import(GoogleLoginApplicationTest.ThrowingTestController.class)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "GOOGLE_CLIENT_ID=test-client-id",
      "GOOGLE_CLIENT_SECRET=test-client-secret",
      "FRONTEND_BASE_URL=http://127.0.0.1:5173",
      "ADMINISTRATOR_EMAILS=Owner@Example.com, metrics-owner@example.com, promoted@example.com, suspended-owner@example.com, stale-owner@example.com, racing-owner@example.com"
    })
@org.springframework.test.context.ActiveProfiles("oauth")
class GoogleLoginApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final GoogleLoginService googleLoginService;
  private final UserRegistrationService userRegistrationService;
  private final JdbcTemplate jdbcTemplate;
  private final MeterRegistry meterRegistry;
  private final int serverPort;
  private final MockMvc mockMvc;

  @Autowired
  GoogleLoginApplicationTest(
      GoogleLoginService googleLoginService,
      UserRegistrationService userRegistrationService,
      JdbcTemplate jdbcTemplate,
      MeterRegistry meterRegistry,
      @LocalServerPort int serverPort,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.userRegistrationService = userRegistrationService;
    this.jdbcTemplate = jdbcTemplate;
    this.meterRegistry = meterRegistry;
    this.serverPort = serverPort;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void usesReadCommittedTransactionIsolation() {
    assertThat(jdbcTemplate.queryForObject("show transaction_isolation", String.class))
        .isEqualTo("read committed");
  }

  @Test
  void sendsThePublicFrontendCallbackToGoogle() throws Exception {
    mockMvc
        .perform(
            get("/oauth2/authorization/google")
                .with(
                    request -> {
                      request.setScheme("http");
                      request.setServerName("127.0.0.1");
                      request.setServerPort(5173);
                      return request;
                    }))
        .andExpect(status().is3xxRedirection())
        .andExpect(
            header()
                .string(
                    "Location",
                    containsString("redirect_uri=http://127.0.0.1:5173/login/oauth2/code/google")));
  }

  @Test
  void canonicalizesTheOAuthOriginBeforeCreatingTheServerSession() throws Exception {
    HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
    HttpResponse<Void> response =
        client.send(
            HttpRequest.newBuilder(
                    URI.create(
                        "http://127.0.0.1:"
                            + serverPort
                            + "/oauth2/authorization/google?remember-me=true"))
                .header("X-Forwarded-Host", "localhost:5173")
                .header("X-Forwarded-Proto", "http")
                .build(),
            HttpResponse.BodyHandlers.discarding());

    assertThat(response.statusCode()).isEqualTo(303);
    assertThat(response.headers().firstValue("Location"))
        .contains("http://127.0.0.1:5173/oauth2/authorization/google?remember-me=true");
    assertThat(response.headers().allValues("Set-Cookie"))
        .noneMatch(cookie -> cookie.startsWith("SESSION="));

    HttpResponse<Void> canonicalResponse =
        client.send(
            HttpRequest.newBuilder(
                    URI.create(
                        "http://127.0.0.1:"
                            + serverPort
                            + "/oauth2/authorization/google?remember-me=true"))
                .header("X-Forwarded-Host", "127.0.0.1:5173")
                .header("X-Forwarded-Proto", "http")
                .build(),
            HttpResponse.BodyHandlers.discarding());

    assertThat(canonicalResponse.statusCode()).isEqualTo(302);
    assertThat(canonicalResponse.headers().firstValue("Location"))
        .hasValueSatisfying(
            location -> assertThat(location).startsWith("https://accounts.google.com/"));
    assertThat(canonicalResponse.headers().allValues("Set-Cookie"))
        .anyMatch(cookie -> cookie.startsWith("SESSION="));
  }

  @Test
  void keepsTheRememberMePreferenceInTheShortLivedOAuthSession() throws Exception {
    HttpResponse<Void> response =
        HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build()
            .send(
                HttpRequest.newBuilder(
                        URI.create(
                            "http://127.0.0.1:"
                                + serverPort
                                + "/oauth2/authorization/google?remember-me=true"))
                    .header("X-Forwarded-Host", "127.0.0.1:5173")
                    .header("X-Forwarded-Proto", "http")
                    .build(),
                HttpResponse.BodyHandlers.discarding());

    assertThat(response.statusCode()).isEqualTo(302);
    assertThat(response.headers().allValues("Set-Cookie"))
        .anySatisfy(
            cookie ->
                assertThat(cookie)
                    .startsWith("SESSION=")
                    .doesNotContain("Max-Age")
                    .contains("HttpOnly")
                    .contains("SameSite=Lax"));
    assertThat(
            jdbcTemplate.queryForObject(
                "select max(max_inactive_interval) from spring_session", Integer.class))
        .isEqualTo((int) java.time.Duration.ofMinutes(30).toSeconds());
  }

  @Test
  void exposesHttpMetricsOnlyToAnActiveAdministrator() throws Exception {
    AuthenticatedUser administrator =
        googleLoginService.authenticate(
            GoogleIdentity.verified(
                "https://accounts.google.com",
                "metrics-administrator-subject",
                "metrics-owner@example.com",
                true,
                "Metrics owner",
                null),
            Instant.parse("2026-09-09T09:00:00Z"));

    double requestsBefore = recordedHttpRequestCount();
    HttpResponse<Void> healthResponse =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + serverPort + "/actuator/health"))
                    .header("X-Request-ID", "metrics-health-request")
                    .build(),
                HttpResponse.BodyHandlers.discarding());

    assertThat(healthResponse.statusCode()).isEqualTo(200);
    assertThat(healthResponse.headers().firstValue("X-Request-ID"))
        .contains("metrics-health-request");
    assertThat(recordedHttpRequestCount()).isGreaterThan(requestsBefore);
    mockMvc
        .perform(
            get("/actuator/metrics/http.server.requests")
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("http.server.requests"))
        .andExpect(jsonPath("$.measurements[*].statistic", hasItem("COUNT")))
        .andExpect(jsonPath("$.measurements[*].statistic", hasItem("TOTAL_TIME")))
        .andExpect(jsonPath("$.measurements[*].statistic", hasItem("MAX")));
  }

  private double recordedHttpRequestCount() {
    return meterRegistry.find("http.server.requests").timers().stream()
        .mapToDouble(timer -> timer.count())
        .sum();
  }

  @Test
  void sanitizesUnhandledExceptionsAtTheHttpBoundary(CapturedOutput output) throws Exception {
    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(
                        URI.create(
                            "http://127.0.0.1:" + serverPort + "/login/test-unhandled-error"))
                    .header("X-Request-ID", "unhandled-error-request")
                    .build(),
                HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(500);
    assertThat(response.body())
        .contains("\"code\":\"internal_error\"")
        .contains("\"requestId\":\"unhandled-error-request\"")
        .doesNotContain("secret@example.com")
        .doesNotContain("secret-token-value");
    assertThat(output)
        .contains("event=http_request_failed")
        .contains("requestId=unhandled-error-request")
        .contains("path=/login/test-unhandled-error")
        .contains("exceptionType=ServletException")
        .doesNotContain("secret@example.com")
        .doesNotContain("secret-token-value");
  }

  @Test
  void deniesHttpMetricsToARegularActiveUser() throws Exception {
    AuthenticatedUser user =
        googleLoginService.authenticate(
            GoogleIdentity.verified(
                "https://accounts.google.com",
                "metrics-user-subject",
                "metrics-user@example.com",
                true,
                "Metrics user",
                null),
            Instant.parse("2026-09-09T09:05:00Z"));

    mockMvc
        .perform(
            get("/actuator/metrics/http.server.requests")
                .with(authentication(sessionAuthentication(user))))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(get("/actuator").with(authentication(sessionAuthentication(user))))
        .andExpect(status().isForbidden());
  }

  @Test
  void createsAnAllowlistedGoogleAccountAsAnActiveAdministrator() {
    GoogleIdentity identity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "administrator-subject",
            "OWNER@example.com",
            true,
            "Owner",
            null);

    AuthenticatedUser administrator =
        googleLoginService.authenticate(identity, Instant.parse("2026-09-03T08:00:00Z"));

    assertThat(administrator.status()).isEqualTo(AppUserStatus.ACTIVE);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from user_role where user_id = ? and role = 'ADMIN'",
                Integer.class,
                administrator.id()))
        .isEqualTo(1);
    assertThat(
            jdbcTemplate.queryForObject(
                "select action from admin_audit_log where target_user_id = ?",
                String.class,
                administrator.id()))
        .isEqualTo("BOOTSTRAP_ADMIN_CREATED");
  }

  @Test
  void refusesDirectAdministratorRegistrationForAnEmailOutsideTheAllowlist() {
    GoogleIdentity identity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "unauthorized-administrator-subject",
            "unauthorized-administrator@example.com",
            true,
            "Unauthorized administrator",
            null);

    assertThatThrownBy(
            () ->
                userRegistrationService.registerAdministrator(
                    identity, Instant.parse("2026-09-03T08:10:00Z")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Email is not configured for administrator bootstrap");

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from app_user where email = ?", Integer.class, identity.email()))
        .isZero();
  }

  @Test
  void promotesAnExistingActiveAccountWhenItsEmailBecomesAllowlisted() {
    GoogleIdentity firstLogin =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "promoted-administrator-subject",
            "before-promotion@example.com",
            true,
            "Future administrator",
            null);
    GoogleIdentity allowlistedLogin =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "promoted-administrator-subject",
            "promoted@example.com",
            true,
            "Administrator",
            null);
    Instant promotedAt = Instant.parse("2026-09-03T08:30:00Z");
    AuthenticatedUser existingUser =
        googleLoginService.authenticate(firstLogin, Instant.parse("2026-09-03T08:20:00Z"));

    AuthenticatedUser administrator = googleLoginService.authenticate(allowlistedLogin, promotedAt);

    assertThat(existingUser.status()).isEqualTo(AppUserStatus.ACTIVE);
    assertThat(administrator.id()).isEqualTo(existingUser.id());
    assertThat(administrator.status()).isEqualTo(AppUserStatus.ACTIVE);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from user_role where user_id = ? and role = 'ADMIN'",
                Integer.class,
                administrator.id()))
        .isEqualTo(1);
    assertThat(
            jdbcTemplate.queryForObject(
                "select action from admin_audit_log where target_user_id = ?",
                String.class,
                administrator.id()))
        .isEqualTo("BOOTSTRAP_ADMIN_PROMOTED");
  }

  @Test
  void doesNotReactivateASuspendedAccountThroughTheAdministratorAllowlist() {
    GoogleIdentity firstLogin =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "suspended-administrator-subject",
            "before-suspension@example.com",
            true,
            "Future suspended administrator",
            null);
    AuthenticatedUser user =
        googleLoginService.authenticate(firstLogin, Instant.parse("2026-09-03T08:40:00Z"));
    jdbcTemplate.update("update app_user set status = 'SUSPENDED' where id = ?", user.id());
    GoogleIdentity allowlistedLogin =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "suspended-administrator-subject",
            "suspended-owner@example.com",
            true,
            "Suspended administrator",
            null);

    AuthenticatedUser suspended =
        googleLoginService.authenticate(allowlistedLogin, Instant.parse("2026-09-03T08:50:00Z"));

    assertThat(suspended.status()).isEqualTo(AppUserStatus.SUSPENDED);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from user_role where user_id = ? and role = 'ADMIN'",
                Integer.class,
                user.id()))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from admin_audit_log where target_user_id = ?",
                Integer.class,
                user.id()))
        .isZero();
  }

  @Test
  void doesNotPromoteAnActiveAccountFromAStaleAllowlistedLogin() {
    GoogleIdentity currentLogin =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "stale-administrator-subject",
            "current-owner@example.com",
            true,
            "Current owner",
            null);
    GoogleIdentity staleAllowlistedLogin =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "stale-administrator-subject",
            "stale-owner@example.com",
            true,
            "Stale owner",
            null);
    AuthenticatedUser existingUser =
        googleLoginService.authenticate(currentLogin, Instant.parse("2026-09-03T09:10:00Z"));

    AuthenticatedUser afterStaleLogin =
        googleLoginService.authenticate(
            staleAllowlistedLogin, Instant.parse("2026-09-03T09:00:00Z"));

    assertThat(afterStaleLogin.status()).isEqualTo(AppUserStatus.ACTIVE);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from user_role where user_id = ? and role = 'ADMIN'",
                Integer.class,
                existingUser.id()))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from admin_audit_log where target_user_id = ?",
                Integer.class,
                existingUser.id()))
        .isZero();
  }

  @Test
  void authorizesEveryProtectedRequestAgainstTheCurrentAccountStatus() throws Exception {
    GoogleIdentity identity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "authorization-status-subject",
            "authorization@example.com",
            true,
            "Authorization learner",
            null);
    AuthenticatedUser user =
        googleLoginService.authenticate(identity, Instant.parse("2026-09-02T10:00:00Z"));
    TestingAuthenticationToken sessionAuthentication = sessionAuthentication(user);

    mockMvc
        .perform(get("/api/v1/protected-test").with(authentication(sessionAuthentication)))
        .andExpect(status().isNotFound());

    jdbcTemplate.update("update app_user set status = 'SUSPENDED' where id = ?", user.id());
    mockMvc
        .perform(get("/api/v1/protected-test").with(authentication(sessionAuthentication)))
        .andExpect(status().isForbidden());
  }

  @Test
  void reusesTheGoogleAccountAndRecordsTheLatestProfile() {
    GoogleIdentity firstProfile =
        GoogleIdentity.verified(
            "accounts.google.com",
            "repeat-login-subject",
            "LEARNER@example.com",
            true,
            "First name",
            null);
    GoogleIdentity updatedProfile =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "repeat-login-subject",
            "renamed@example.com",
            true,
            "Updated name",
            "https://example.com/avatar.png");

    AuthenticatedUser firstLogin =
        googleLoginService.authenticate(firstProfile, Instant.parse("2026-09-01T09:00:00Z"));
    AuthenticatedUser secondLogin =
        googleLoginService.authenticate(updatedProfile, Instant.parse("2026-09-01T10:00:00Z"));

    assertThat(secondLogin).isEqualTo(firstLogin);
    assertThat(firstLogin.status()).isEqualTo(AppUserStatus.ACTIVE);
    assertIdentityRows("repeat-login-subject", "renamed@example.com", firstLogin, 1);
    assertThat(
            jdbcTemplate.queryForObject(
                "select display_name from app_user where id = ?", String.class, firstLogin.id()))
        .isEqualTo("Updated name");
    assertThat(
            jdbcTemplate.queryForObject(
                "select email from app_user where id = ?", String.class, firstLogin.id()))
        .isEqualTo("renamed@example.com");
    assertThat(
            jdbcTemplate.queryForObject(
                "select avatar_url from app_user where id = ?", String.class, firstLogin.id()))
        .isEqualTo("https://example.com/avatar.png");
    assertThat(
            jdbcTemplate.queryForObject(
                "select last_login_at from app_user where id = ?", Instant.class, firstLogin.id()))
        .isEqualTo(Instant.parse("2026-09-01T10:00:00Z"));
    assertThat(
            jdbcTemplate.queryForObject(
                "select issuer from external_identity where user_id = ?",
                String.class,
                firstLogin.id()))
        .isEqualTo("https://accounts.google.com");
    assertThat(
            jdbcTemplate.queryForObject(
                "select email_at_login from external_identity where user_id = ?",
                String.class,
                firstLogin.id()))
        .isEqualTo("renamed@example.com");

    GoogleIdentity staleProfile =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "repeat-login-subject",
            "stale@example.com",
            true,
            "Stale name",
            null);
    googleLoginService.authenticate(staleProfile, Instant.parse("2026-09-01T09:30:00Z"));

    assertThat(
            jdbcTemplate.queryForObject(
                "select display_name from app_user where id = ?", String.class, firstLogin.id()))
        .isEqualTo("Updated name");
    assertThat(
            jdbcTemplate.queryForObject(
                "select email_at_login from external_identity where user_id = ?",
                String.class,
                firstLogin.id()))
        .isEqualTo("renamed@example.com");
    assertThat(
            jdbcTemplate.queryForObject(
                "select last_login_at from app_user where id = ?", Instant.class, firstLogin.id()))
        .isEqualTo(Instant.parse("2026-09-01T10:00:00Z"));
  }

  @Test
  void rejectsUnverifiedEmailAndUnsupportedIssuer() {
    assertThatThrownBy(
            () ->
                GoogleIdentity.verified(
                    "https://accounts.google.com",
                    "unverified-subject",
                    "unverified@example.com",
                    false,
                    "Unverified learner",
                    null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Google email must be verified");
    assertThatThrownBy(
            () ->
                GoogleIdentity.verified(
                    "https://attacker.example.com",
                    "wrong-issuer-subject",
                    "learner@example.com",
                    true,
                    "Learner",
                    null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unsupported Google issuer");
  }

  @Test
  void rejectsANewIdentityThatUsesAnExistingAccountEmail() {
    GoogleIdentity owner =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "email-owner-subject",
            "owned@example.com",
            true,
            "Email owner",
            null);
    GoogleIdentity conflictingIdentity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "email-conflict-subject",
            "owned@example.com",
            true,
            "Different identity",
            null);
    googleLoginService.authenticate(owner, Instant.parse("2026-09-01T12:00:00Z"));

    assertThatThrownBy(
            () ->
                googleLoginService.authenticate(
                    conflictingIdentity, Instant.parse("2026-09-01T12:01:00Z")))
        .isInstanceOf(GoogleEmailAlreadyRegisteredException.class);

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from app_user where email = 'owned@example.com'", Integer.class))
        .isEqualTo(1);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from external_identity where subject = 'email-conflict-subject'",
                Integer.class))
        .isZero();
  }

  @Test
  void keepsTheOriginalAccountEmailWhenAKnownIdentityReportsAnOccupiedEmail() {
    GoogleIdentity firstIdentity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "changed-email-subject",
            "original-email@example.com",
            true,
            "Original learner",
            null);
    GoogleIdentity otherIdentity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "occupied-email-subject",
            "occupied-email@example.com",
            true,
            "Other learner",
            null);
    AuthenticatedUser firstUser =
        googleLoginService.authenticate(firstIdentity, Instant.parse("2026-09-01T12:10:00Z"));
    googleLoginService.authenticate(otherIdentity, Instant.parse("2026-09-01T12:11:00Z"));
    GoogleIdentity changedIdentity =
        GoogleIdentity.verified(
            "https://accounts.google.com",
            "changed-email-subject",
            "occupied-email@example.com",
            true,
            "Original learner",
            null);

    assertThat(
            googleLoginService.authenticate(changedIdentity, Instant.parse("2026-09-01T12:12:00Z")))
        .isEqualTo(firstUser);
    assertThat(
            jdbcTemplate.queryForObject(
                "select email from app_user where id = ?", String.class, firstUser.id()))
        .isEqualTo("original-email@example.com");
    assertThat(
            jdbcTemplate.queryForObject(
                "select email_at_login from external_identity where user_id = ?",
                String.class,
                firstUser.id()))
        .isEqualTo("occupied-email@example.com");
  }

  @Test
  void rollsBackEveryAccountRowWhenRoleCreationFails() {
    jdbcTemplate.execute(
        """
        create function fail_rollback_test_user_role()
        returns trigger
        language plpgsql
        as $$
        begin
          if exists (
            select 1 from app_user
            where id = new.user_id and email = 'rollback@example.com'
          ) then
            raise exception 'forced user role failure';
          end if;
          return new;
        end;
        $$
        """);
    jdbcTemplate.execute(
        """
        create trigger fail_rollback_test_user_role
        before insert on user_role
        for each row execute function fail_rollback_test_user_role()
        """);

    try {
      GoogleIdentity identity =
          GoogleIdentity.verified(
              "https://accounts.google.com",
              "rollback-subject",
              "rollback@example.com",
              true,
              "Rollback learner",
              null);

      assertThatThrownBy(
              () ->
                  googleLoginService.authenticate(identity, Instant.parse("2026-09-01T13:00:00Z")))
          .isInstanceOf(DataAccessException.class);
    } finally {
      jdbcTemplate.execute("drop trigger fail_rollback_test_user_role on user_role");
      jdbcTemplate.execute("drop function fail_rollback_test_user_role()");
    }

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from app_user where email = 'rollback@example.com'",
                Integer.class))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from external_identity where subject = 'rollback-subject'",
                Integer.class))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*) from user_role role
                join app_user app_user on app_user.id = role.user_id
                where app_user.email = 'rollback@example.com'
                """,
                Integer.class))
        .isZero();
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }

  private void assertIdentityRows(
      String subject, String email, AuthenticatedUser authenticatedUser, int expectedCount) {
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from app_user where email = ?", Integer.class, email))
        .isEqualTo(expectedCount);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from external_identity where subject = ?", Integer.class, subject))
        .isEqualTo(expectedCount);
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from user_role where user_id = ? and role = 'USER'",
                Integer.class,
                authenticatedUser.id()))
        .isEqualTo(expectedCount);
  }

  @RestController
  static class ThrowingTestController {

    @GetMapping("/login/test-unhandled-error")
    void fail() {
      throw new IllegalStateException("secret@example.com secret-token-value");
    }
  }
}
