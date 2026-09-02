package com.interviewroadmap.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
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
@org.springframework.test.context.ActiveProfiles("oauth")
class GoogleLoginApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final GoogleLoginService googleLoginService;
  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;

  @Autowired
  GoogleLoginApplicationTest(
      GoogleLoginService googleLoginService,
      JdbcTemplate jdbcTemplate,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void usesReadCommittedTransactionIsolation() {
    assertThat(jdbcTemplate.queryForObject("show transaction_isolation", String.class))
        .isEqualTo("read committed");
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
        .andExpect(status().isForbidden());

    jdbcTemplate.update("update app_user set status = 'ACTIVE' where id = ?", user.id());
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
    assertThat(firstLogin.status()).isEqualTo(AppUserStatus.PENDING);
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
  void rollsBackEveryAccountRowWhenThePendingRequestFails() {
    jdbcTemplate.execute(
        """
        create function fail_rollback_test_access_request()
        returns trigger
        language plpgsql
        as $$
        begin
          if exists (
            select 1 from app_user
            where id = new.user_id and email = 'rollback@example.com'
          ) then
            raise exception 'forced access request failure';
          end if;
          return new;
        end;
        $$
        """);
    jdbcTemplate.execute(
        """
        create trigger fail_rollback_test_access_request
        before insert on access_request
        for each row execute function fail_rollback_test_access_request()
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
      jdbcTemplate.execute("drop trigger fail_rollback_test_access_request on access_request");
      jdbcTemplate.execute("drop function fail_rollback_test_access_request()");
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
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*) from access_request request
                join app_user app_user on app_user.id = request.user_id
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
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from access_request where user_id = ? and status = 'PENDING'",
                Integer.class,
                authenticatedUser.id()))
        .isEqualTo(expectedCount);
  }
}
