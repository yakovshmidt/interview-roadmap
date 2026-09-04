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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.UserAdministrationService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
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
  private final UserAdministrationService administrationService;
  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;

  @Autowired
  AdminUserApplicationTest(
      GoogleLoginService googleLoginService,
      UserAdministrationService administrationService,
      JdbcTemplate jdbcTemplate,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.administrationService = administrationService;
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void listsPendingUsersForAnActiveAdministrator() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("list");

    mockMvc
        .perform(
            get("/api/v1/admin/users").with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.users[*].userId", hasItem(learner.id().toString())))
        .andExpect(jsonPath("$.users[*].email", hasItem("list@example.com")))
        .andExpect(jsonPath("$.users[*].status", hasItem("PENDING")));
  }

  @Test
  void deniesTheAdminApiToANonAdministrator() throws Exception {
    AuthenticatedUser learner = pendingLearner("denied");
    jdbcTemplate.update("update app_user set status = 'ACTIVE' where id = ?", learner.id());

    mockMvc
        .perform(get("/api/v1/admin/users").with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());
  }

  @Test
  void approvesOnceAndRejectsAConflictingDecision() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("approve");

    performDecision(learner.id(), "approve", administrator).andExpect(status().isNoContent());
    performDecision(learner.id(), "approve", administrator).andExpect(status().isNoContent());

    assertThat(userStatus(learner.id())).isEqualTo("ACTIVE");
    assertThat(auditCount("USER_APPROVED", administrator.id(), learner.id())).isOne();

    performDecision(learner.id(), "reject", administrator)
        .andExpect(status().isConflict())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("USER_STATUS_CONFLICT"));
    assertThat(auditCount("USER_APPROVED", administrator.id(), learner.id())).isOne();
  }

  @Test
  void rejectsOnceAndApprovingARejectedUserConflicts() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("reject");

    performDecision(learner.id(), "reject", administrator).andExpect(status().isNoContent());
    performDecision(learner.id(), "reject", administrator).andExpect(status().isNoContent());

    assertThat(userStatus(learner.id())).isEqualTo("REJECTED");
    assertThat(auditCount("USER_REJECTED", administrator.id(), learner.id())).isOne();

    performDecision(learner.id(), "approve", administrator).andExpect(status().isConflict());
    assertThat(auditCount("USER_REJECTED", administrator.id(), learner.id())).isOne();
  }

  @Test
  void grantsAnActiveTrackOnceToAnActiveUser() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("track-grant");
    administrationService.approve(learner.id(), administrator.id());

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
    AuthenticatedUser learner = pendingLearner("list-track-grants");
    administrationService.approve(learner.id(), administrator.id());
    performTrackGrant(learner.id(), "algorithms", administrator).andExpect(status().isNoContent());

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/track-grants", learner.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tracks[0].trackKey").value("algorithms"))
        .andExpect(jsonPath("$.tracks[0].title").value("Algorithms"))
        .andExpect(jsonPath("$.tracks[0].granted").value(true))
        .andExpect(jsonPath("$.tracks.length()").value(1));
  }

  @Test
  void revokesAndReactivatesATrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("revoke-track-grant");
    administrationService.approve(learner.id(), administrator.id());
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
  void rejectsATrackGrantForAPendingUser() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("pending-track-grant");

    performTrackGrant(learner.id(), "algorithms", administrator)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("USER_NOT_ACTIVE"));

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ?", Integer.class, learner.id()))
        .isZero();
  }

  @Test
  void returnsNotFoundForAnUnknownTrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("unknown-track-grant");
    administrationService.approve(learner.id(), administrator.id());

    performTrackGrant(learner.id(), "unknown-track", administrator)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("TRACK_NOT_FOUND"));
  }

  @Test
  void rejectsAnInvalidTrackKey() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("invalid-track-key");
    administrationService.approve(learner.id(), administrator.id());

    performTrackGrant(learner.id(), "Not A Slug", administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_TRACK_KEY"));
  }

  @Test
  void requiresCsrfForAStateChangingDecision() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("csrf");

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/approve", learner.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isForbidden());

    assertThat(userStatus(learner.id())).isEqualTo("PENDING");
  }

  @Test
  void requiresCsrfForATrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("track-grant-csrf");
    administrationService.approve(learner.id(), administrator.id());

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
    AuthenticatedUser learner = pendingLearner("track-revoke-csrf");
    administrationService.approve(learner.id(), administrator.id());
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
  void returnsNotFoundForAnUnknownUser() throws Exception {
    AuthenticatedUser administrator = administrator();

    performDecision(UUID.randomUUID(), "approve", administrator)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  void exposesTheAdminContractInLocalOpenApi() throws Exception {
    mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());

    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/admin/users'].get.operationId").value("listUsers"))
        .andExpect(jsonPath("$.paths['/api/v1/admin/users'].get.responses['200']").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/approve'].post.operationId")
                .value("approveUser"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/approve'].post.responses['204']")
                .exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/approve'].post.responses['409']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/approve'].post.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/approve'].post.security[0].csrfToken")
                .isArray())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/reject'].post.operationId")
                .value("rejectUser"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].post.operationId")
                .value("grantTrack"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/track-grants'].get.operationId")
                .value("listTrackGrants"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/track-grants/{trackKey}'].delete.operationId")
                .value("revokeTrack"))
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
        .andExpect(jsonPath("$.components.securitySchemes.csrfToken.name").value("X-CSRF-TOKEN"));
  }

  private org.springframework.test.web.servlet.ResultActions performDecision(
      UUID userId, String decision, AuthenticatedUser administrator) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/users/{userId}/{decision}", userId, decision)
            .with(authentication(sessionAuthentication(administrator)))
            .with(csrf()));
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

  private AuthenticatedUser pendingLearner(String key) {
    AuthenticatedUser learner =
        authenticate(key + "-subject", key + "@example.com", "Learner " + key);
    assertThat(learner.status()).isEqualTo(AppUserStatus.PENDING);
    return learner;
  }

  private AuthenticatedUser authenticate(String subject, String email, String displayName) {
    GoogleIdentity identity =
        GoogleIdentity.verified(
            "https://accounts.google.com", subject, email, true, displayName, null);
    return googleLoginService.authenticate(identity, Instant.parse("2026-09-03T12:00:00Z"));
  }

  private String userStatus(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select status from app_user where id = ?", String.class, userId);
  }

  private int auditCount(String action, UUID actorId, UUID targetId) {
    return jdbcTemplate.queryForObject(
        """
        select count(*) from admin_audit_log
        where action = ? and actor_user_id = ? and target_user_id = ?
        """,
        Integer.class,
        action,
        actorId,
        targetId);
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
