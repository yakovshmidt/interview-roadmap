package com.interviewroadmap.identity.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.LocalCredentialService;
import com.interviewroadmap.identity.service.TrackGrantService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.context.ActiveProfiles;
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
      "FRONTEND_BASE_URL=http://127.0.0.1:5173",
      "ADMINISTRATOR_EMAILS=admin@example.com"
    })
@ActiveProfiles({"local", "oauth"})
class AdminUserApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final GoogleLoginService googleLoginService;
  private final LocalCredentialService localCredentialService;
  private final TrackGrantService trackGrantService;
  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;

  @Autowired
  AdminUserApplicationTest(
      GoogleLoginService googleLoginService,
      LocalCredentialService localCredentialService,
      TrackGrantService trackGrantService,
      JdbcTemplate jdbcTemplate,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.localCredentialService = localCredentialService;
    this.trackGrantService = trackGrantService;
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void listsRegisteredUsersForAnActiveAdministrator() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("list");
    AuthenticatedUser otherAdministrator = activeLearner("other-admin");
    localCredentialService.register(
        "local-list-user", "local-list@example.com", "local-list-password");
    jdbcTemplate.update(
        "insert into user_role (user_id, role) values (?, 'ADMIN')", otherAdministrator.id());

    mockMvc
        .perform(
            get("/api/v1/admin/users").with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.users[*].userId", hasItem(learner.id().toString())))
        .andExpect(jsonPath("$.users[*].email", hasItem("list@example.com")))
        .andExpect(jsonPath("$.users[*].status", hasItem("ACTIVE")))
        .andExpect(jsonPath("$.users[?(@.email == 'list@example.com')].emailVerified").value(true))
        .andExpect(
            jsonPath("$.users[?(@.email == 'local-list@example.com')].emailVerified").value(false))
        .andExpect(jsonPath("$.users[?(@.email == 'list@example.com')].administrator").value(false))
        .andExpect(jsonPath("$.users[?(@.email == 'admin@example.com')].administrator").value(true))
        .andExpect(
            jsonPath("$.users[?(@.email == 'other-admin@example.com')].administrator").value(true))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20))
        .andExpect(jsonPath("$.totalElements").isNumber())
        .andExpect(jsonPath("$.totalPages").isNumber());

    mockMvc
        .perform(
            get("/api/v1/admin/users")
                .param("administrator", "true")
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.users[?(@.email == 'admin@example.com')].administrator").value(true))
        .andExpect(
            jsonPath("$.users[?(@.email == 'other-admin@example.com')].administrator").value(true))
        .andExpect(jsonPath("$.users[?(@.email == 'list@example.com')]").isEmpty());
  }

  @Test
  void searchesFiltersSortsAndPaginatesUsersOnTheServer() throws Exception {
    AuthenticatedUser administrator = administrator();
    activeLearner("zulu-search");
    activeLearner("alpha-search");

    mockMvc
        .perform(
            get("/api/v1/admin/users")
                .param("search", "search@example.com")
                .param("status", "ACTIVE")
                .param("page", "0")
                .param("size", "1")
                .param("sort", "name")
                .param("direction", "ASC")
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.users.length()").value(1))
        .andExpect(jsonPath("$.users[0].displayName").value("Learner alpha-search"))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(1))
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.totalPages").value(2));

    mockMvc
        .perform(
            get("/api/v1/admin/users")
                .param("size", "101")
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_USER_SEARCH"));
  }

  @Test
  void treatsSearchMetacharactersAsLiteralText() throws Exception {
    AuthenticatedUser administrator = administrator();
    authenticate(
        "literal-search-subject", "literal-search@example.com", "Literal %_! search account");

    for (String search : List.of("%", "_", "!", "%_!")) {
      mockMvc
          .perform(
              get("/api/v1/admin/users")
                  .param("search", search)
                  .param("administrator", "false")
                  .with(authentication(sessionAuthentication(administrator))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.totalElements").value(1))
          .andExpect(jsonPath("$.users[0].email").value("literal-search@example.com"));
    }
  }

  @Test
  void returnsUnauthorizedWithoutMaterializingASessionForAnAnonymousAdminApiRequest()
      throws Exception {
    int sessionsBefore =
        jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class);

    mockMvc
        .perform(get("/api/v1/admin/users"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().doesNotExist("Location"))
        .andExpect(header().doesNotExist("Set-Cookie"));

    assertThat(jdbcTemplate.queryForObject("select count(*) from spring_session", Integer.class))
        .isEqualTo(sessionsBefore);
  }

  @Test
  void deniesTheAdminApiToANonAdministrator() throws Exception {
    AuthenticatedUser learner = activeLearner("denied");
    jdbcTemplate.update("update app_user set status = 'ACTIVE' where id = ?", learner.id());

    mockMvc
        .perform(get("/api/v1/admin/users").with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());
  }

  @Test
  void grantsAnActiveTrackOnceToAnActiveUser() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("track-grant");

    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());
    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from track_grant grant_record
                join track track on track.id = grant_record.track_id
                where grant_record.user_id = ?
                  and track.key = 'algorithms'
                  and grant_record.status = 'ACTIVE'
                  and grant_record.granted_by = ?
                """,
                Integer.class,
                learner.id(),
                administrator.id()))
        .isOne();
    assertThat(trackAuditCount(administrator.id(), learner.id(), "algorithms")).isOne();
  }

  @Test
  void listsActiveTracksAndTheirGrantStateForAnActiveUser() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("list-track-grants");
    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/track-grants", learner.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks[0].trackKey").value("algorithms"))
        .andExpect(jsonPath("$.tracks[0].title").value("Algorithms"))
        .andExpect(jsonPath("$.tracks[0].granted").value(true))
        .andExpect(jsonPath("$.tracks[1].trackKey").value("system-design"))
        .andExpect(jsonPath("$.tracks[1].title").value("System Design"))
        .andExpect(jsonPath("$.tracks[1].granted").value(false))
        .andExpect(jsonPath("$.tracks[2].trackKey").value("behavioral"))
        .andExpect(jsonPath("$.tracks[2].title").value("Behavioral"))
        .andExpect(jsonPath("$.tracks[2].granted").value(false))
        .andExpect(jsonPath("$.tracks[3].trackKey").value("cv"))
        .andExpect(jsonPath("$.tracks[3].title").value("CV"))
        .andExpect(jsonPath("$.tracks[3].granted").value(false))
        .andExpect(jsonPath("$.tracks[4].trackKey").value("job-search"))
        .andExpect(jsonPath("$.tracks[4].title").value("Job Search"))
        .andExpect(jsonPath("$.tracks[4].granted").value(false))
        .andExpect(jsonPath("$.tracks.length()").value(5));
  }

  @Test
  void revokesAndReactivatesATrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("revoke-track-grant");
    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    performTrackRevoke(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());
    performTrackRevoke(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    assertThat(trackGrantStatus(learner.id(), "algorithms")).isEqualTo("REVOKED");
    assertThat(trackAuditCount("TRACK_REVOKED", administrator.id(), learner.id(), "algorithms"))
        .isOne();

    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    assertThat(trackGrantStatus(learner.id(), "algorithms")).isEqualTo("ACTIVE");
    assertThat(trackAuditCount("TRACK_GRANTED", administrator.id(), learner.id(), "algorithms"))
        .isEqualTo(2);
  }

  @Test
  void letsAnAdministratorCustomizeTheirPersonalRoadmapTracks() throws Exception {
    AuthenticatedUser administrator = administrator();

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/track-grants", administrator.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks[?(@.trackKey == 'system-design')].granted").value(true));

    performTrackRevoke(administrator.id(), "system-design", administrator)
        .andExpect(status().isNoContent());

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/track-grants", administrator.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks[?(@.trackKey == 'system-design')].granted").value(false));
    assertThat(trackGrantStatus(administrator.id(), "system-design")).isEqualTo("REVOKED");

    performTrackGrant(administrator.id(), "system-design", administrator)
        .andExpect(status().isNoContent());

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/track-grants", administrator.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks[?(@.trackKey == 'system-design')].granted").value(true));
  }

  @Test
  void preventsAnAdministratorFromManagingAnotherAdministratorsTracks() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser otherAdministrator = activeLearner("protected-admin");
    jdbcTemplate.update(
        "insert into user_role (user_id, role) values (?, 'ADMIN')", otherAdministrator.id());

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/track-grants", otherAdministrator.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isForbidden());
    performTrackGrant(otherAdministrator.id(), "algorithms", administrator)
        .andExpect(status().isForbidden());
    performTrackRevoke(otherAdministrator.id(), "algorithms", administrator)
        .andExpect(status().isForbidden());
  }

  @Test
  void concurrentlyRemovingAnAdministratorsDefaultTrackIsIdempotent() throws Exception {
    AuthenticatedUser administrator = administrator();
    try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
      CompletableFuture<Void> first =
          CompletableFuture.runAsync(
              () -> trackGrantService.revoke(administrator.id(), "algorithms", administrator.id()),
              executor);
      CompletableFuture<Void> second =
          CompletableFuture.runAsync(
              () -> trackGrantService.revoke(administrator.id(), "algorithms", administrator.id()),
              executor);

      CompletableFuture.allOf(first, second).get(5, TimeUnit.SECONDS);
    }

    assertThat(trackGrantStatus(administrator.id(), "algorithms")).isEqualTo("REVOKED");
    assertThat(
            trackAuditCount("TRACK_REVOKED", administrator.id(), administrator.id(), "algorithms"))
        .isOne();
  }

  @Test
  void returnsNotFoundForAnUnknownTrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("unknown-track-grant");

    performTrackGrant(learner.id(), "unknown-track", administrator)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("TRACK_NOT_FOUND"));
  }

  @Test
  void rejectsAnInvalidTrackKey() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("invalid-track-key");

    performTrackGrant(learner.id(), "Not A Slug", administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_TRACK_KEY"));
  }

  @Test
  void requiresCsrfForATrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("track-grant-csrf");

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/track-grants", learner.id())
                .with(authentication(sessionAuthentication(administrator)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"trackKey\":\"algorithms\"}"))
        .andExpect(status().isForbidden());

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ?", Integer.class, learner.id()))
        .isZero();
  }

  @Test
  void requiresCsrfForATrackRevoke() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = activeLearner("track-revoke-csrf");
    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    mockMvc
        .perform(
            delete(
                    "/api/v1/admin/users/{userId}/track-grants/{trackKey}",
                    learner.id(),
                    "algorithms")
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isForbidden());

    assertThat(trackGrantStatus(learner.id(), "algorithms")).isEqualTo("ACTIVE");
  }

  @Test
  void exposesTheAdminContractInLocalOpenApi() throws Exception {
    mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());

    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/admin/users'].get.operationId").value("listUsers"))
        .andExpect(jsonPath("$.paths['/api/v1/admin/users'].get.responses['200']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/admin/users'].get.responses['401']").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].post.operationId")
                .value("grantTrack"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].get.operationId")
                .value("listTrackGrants"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].get.responses['401']")
                .exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].post.responses['401']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/track-grants/{trackKey}'].delete.operationId")
                .value("revokeTrack"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/track-grants/{trackKey}'].delete.responses['401']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/track-grants/{trackKey}'].delete.security[0].csrfToken")
                .isArray())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].post.security.length()")
                .value(1))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/track-grants'].post.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/track-grants'].post.security[0].csrfToken")
                .isArray())
        .andExpect(jsonPath("$.components.schemas.GrantTrackRequest").exists())
        .andExpect(jsonPath("$.components.schemas.TrackGrantOptionsResponse").exists())
        .andExpect(jsonPath("$.components.schemas.GrantTrackRequest.required[0]").value("trackKey"))
        .andExpect(
            jsonPath("$.components.schemas.GrantTrackRequest.properties.trackKey.maxLength")
                .value(100))
        .andExpect(
            jsonPath("$.components.schemas.GrantTrackRequest.properties.trackKey.pattern")
                .value("^[a-z0-9]+(?:-[a-z0-9]+)*$"))
        .andExpect(jsonPath("$.components.schemas.UsersResponse").exists())
        .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security[0].csrfToken").isArray())
        .andExpect(
            jsonPath("$.components.schemas.RegisterCredentialsRequest.properties.confirmPassword")
                .exists())
        .andExpect(
            jsonPath("$.components.schemas.RegisterCredentialsRequest.properties.passwordConfirmed")
                .doesNotExist())
        .andExpect(
            jsonPath("$.components.schemas.UserResponse.properties.administrator.type")
                .value("boolean"))
        .andExpect(
            jsonPath("$.components.schemas.UserResponse.properties.emailVerified.type")
                .value("boolean"))
        .andExpect(jsonPath("$.components.securitySchemes.csrfToken.name").value("X-CSRF-TOKEN"));
  }

  private org.springframework.test.web.servlet.ResultActions performTrackGrant(
      UUID userId, String trackKey, AuthenticatedUser administrator) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/users/{userId}/track-grants", userId)
            .with(authentication(sessionAuthentication(administrator)))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"trackKey\":\"%s\"}".formatted(trackKey)));
  }

  private org.springframework.test.web.servlet.ResultActions performTrackRevoke(
      UUID userId, String trackKey, AuthenticatedUser administrator) throws Exception {
    return mockMvc.perform(
        delete("/api/v1/admin/users/{userId}/track-grants/{trackKey}", userId, trackKey)
            .with(authentication(sessionAuthentication(administrator)))
            .with(csrf()));
  }

  private AuthenticatedUser administrator() {
    return authenticate("administrator-subject", "admin@example.com", "Administrator");
  }

  private AuthenticatedUser activeLearner(String key) {
    AuthenticatedUser learner =
        authenticate(key + "-subject", key + "@example.com", "Learner " + key);
    assertThat(learner.status()).isEqualTo(AppUserStatus.ACTIVE);
    return learner;
  }

  private AuthenticatedUser authenticate(String subject, String email, String displayName) {
    GoogleIdentity identity =
        GoogleIdentity.verified(
            "https://accounts.google.com", subject, email, true, displayName, null);
    return googleLoginService.authenticate(identity, Instant.parse("2026-09-03T12:00:00Z"));
  }

  private String trackGrantStatus(UUID userId, String trackKey) {
    return jdbcTemplate.queryForObject(
        """
        select grant_record.status
        from track_grant grant_record
        join track track on track.id = grant_record.track_id
        where grant_record.user_id = ? and track.key = ?
        """,
        String.class,
        userId,
        trackKey);
  }

  private int trackAuditCount(UUID actorId, UUID targetId, String trackKey) {
    return trackAuditCount("TRACK_GRANTED", actorId, targetId, trackKey);
  }

  private int trackAuditCount(String action, UUID actorId, UUID targetId, String trackKey) {
    return jdbcTemplate.queryForObject(
        """
        select count(*)
        from admin_audit_log audit
        join track track on track.id = audit.track_id
        where audit.action = ?
          and audit.actor_user_id = ?
          and audit.target_user_id = ?
          and track.key = ?
        """,
        Integer.class,
        action,
        actorId,
        targetId,
        trackKey);
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
