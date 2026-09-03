package com.interviewroadmap.identity.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.catalog.service.ActiveTrackNotFoundException;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.identity.service.UserAdministrationService;
import com.interviewroadmap.identity.service.UserStatusConflictException;
import com.interviewroadmap.identity.service.UserTrackGrantConflictException;
import java.sql.Connection;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.sql.DataSource;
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
  private final TrackGrantService trackGrantService;
  private final JdbcTemplate jdbcTemplate;
  private final DataSource dataSource;
  private final MockMvc mockMvc;

  @Autowired
  AdminUserApplicationTest(
      GoogleLoginService googleLoginService,
      UserAdministrationService administrationService,
      TrackGrantService trackGrantService,
      JdbcTemplate jdbcTemplate,
      DataSource dataSource,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.administrationService = administrationService;
    this.trackGrantService = trackGrantService;
    this.jdbcTemplate = jdbcTemplate;
    this.dataSource = dataSource;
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
                join learning_track track on track.id = grant_record.track_id
                where grant_record.user_id = ?
                  and track.key = 'algorithms'
                  and grant_record.status = 'ACTIVE'
                  and grant_record.source = 'MANUAL'
                  and grant_record.granted_by = ?
                """,
                Integer.class,
                learner.id(),
                administrator.id()))
        .isOne();
    assertThat(trackAuditCount(administrator.id(), learner.id(), "algorithms")).isOne();
  }

  @Test
  void serializesConcurrentTrackGrantRetries() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("concurrent-track-grant");
    administrationService.approve(learner.id(), administrator.id());
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    try (Connection blockingConnection = dataSource.getConnection()) {
      blockingConnection.setAutoCommit(false);
      try (var lockUser =
          blockingConnection.prepareStatement("select id from app_user where id = ? for update")) {
        lockUser.setObject(1, learner.id());
        lockUser.executeQuery();
      }

      CompletableFuture<Throwable> firstGrant =
          decisionFuture(
              executor,
              () -> trackGrantService.grant(learner.id(), "algorithms", administrator.id()));
      CompletableFuture<Throwable> retryGrant =
          decisionFuture(
              executor,
              () -> trackGrantService.grant(learner.id(), "algorithms", administrator.id()));
      assertStillWaiting(firstGrant);
      assertStillWaiting(retryGrant);

      blockingConnection.commit();

      assertThat(firstGrant.get(5, TimeUnit.SECONDS)).isNull();
      assertThat(retryGrant.get(5, TimeUnit.SECONDS)).isNull();
    } finally {
      executor.close();
    }

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ?", Integer.class, learner.id()))
        .isOne();
    assertThat(trackAuditCount(administrator.id(), learner.id(), "algorithms")).isOne();
  }

  @Test
  void rechecksUserStatusAfterAConcurrentSuspension() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("suspended-during-track-grant");
    administrationService.approve(learner.id(), administrator.id());
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    try (Connection blockingConnection = dataSource.getConnection()) {
      blockingConnection.setAutoCommit(false);
      try (var suspendUser =
          blockingConnection.prepareStatement(
              "update app_user set status = 'SUSPENDED' where id = ?")) {
        suspendUser.setObject(1, learner.id());
        suspendUser.executeUpdate();
      }

      CompletableFuture<Throwable> grant =
          decisionFuture(
              executor,
              () -> trackGrantService.grant(learner.id(), "algorithms", administrator.id()));
      assertStillWaiting(grant);

      blockingConnection.commit();

      assertThat(grant.get(5, TimeUnit.SECONDS))
          .isInstanceOf(UserTrackGrantConflictException.class);
    } finally {
      executor.close();
    }

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ?", Integer.class, learner.id()))
        .isZero();
    assertThat(trackAuditCount(administrator.id(), learner.id(), "algorithms")).isZero();
  }

  @Test
  void rechecksTrackAvailabilityAfterAConcurrentArchival() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("archived-during-track-grant");
    administrationService.approve(learner.id(), administrator.id());
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    try (Connection blockingConnection = dataSource.getConnection()) {
      blockingConnection.setAutoCommit(false);
      try (var archiveTrack =
          blockingConnection.prepareStatement(
              "update learning_track set availability = 'ARCHIVED' where key = 'algorithms'")) {
        archiveTrack.executeUpdate();
      }

      CompletableFuture<Throwable> grant =
          decisionFuture(
              executor,
              () -> trackGrantService.grant(learner.id(), "algorithms", administrator.id()));
      assertStillWaiting(grant);

      blockingConnection.commit();

      assertThat(grant.get(5, TimeUnit.SECONDS)).isInstanceOf(ActiveTrackNotFoundException.class);
    } finally {
      executor.close();
      jdbcTemplate.update(
          "update learning_track set availability = 'ACTIVE' where key = 'algorithms'");
    }

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ?", Integer.class, learner.id()))
        .isZero();
    assertThat(trackAuditCount(administrator.id(), learner.id(), "algorithms")).isZero();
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
  void serializesConcurrentOppositeDecisions() throws Exception {
    AuthenticatedUser firstAdministrator = administrator();
    UUID secondAdministratorId = createDatabaseAdministrator("second-admin@example.com");
    AuthenticatedUser learner = pendingLearner("concurrent-decision");
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    try (Connection blockingConnection = dataSource.getConnection()) {
      blockingConnection.setAutoCommit(false);
      try (var lockUser =
          blockingConnection.prepareStatement("select id from app_user where id = ? for update")) {
        lockUser.setObject(1, learner.id());
        lockUser.executeQuery();
      }

      CompletableFuture<Throwable> approval =
          decisionFuture(
              executor, () -> administrationService.approve(learner.id(), firstAdministrator.id()));
      CompletableFuture<Throwable> rejection =
          decisionFuture(
              executor, () -> administrationService.reject(learner.id(), secondAdministratorId));
      assertStillWaiting(approval);
      assertStillWaiting(rejection);

      blockingConnection.commit();

      Throwable approvalOutcome = approval.get(5, TimeUnit.SECONDS);
      Throwable rejectionOutcome = rejection.get(5, TimeUnit.SECONDS);
      assertThat(
              java.util.stream.Stream.of(approvalOutcome, rejectionOutcome).filter(Objects::isNull))
          .hasSize(1);
      assertThat(
              java.util.stream.Stream.of(approvalOutcome, rejectionOutcome)
                  .filter(Objects::nonNull))
          .singleElement()
          .isInstanceOf(UserStatusConflictException.class);
    } finally {
      executor.close();
    }

    assertThat(userStatus(learner.id())).isIn("ACTIVE", "REJECTED");
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from admin_audit_log where target_user_id = ?",
                Integer.class,
                learner.id()))
        .isOne();
  }

  @Test
  void locksCrossTargetedAdministratorsInAStableOrder() throws Exception {
    AuthenticatedUser firstAdministrator = administrator();
    UUID secondAdministratorId = createDatabaseAdministrator("cross-admin@example.com");
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    CyclicBarrier startTogether = new CyclicBarrier(2);

    try {
      CompletableFuture<Throwable> firstDecision =
          decisionFuture(
              executor,
              () -> {
                await(startTogether);
                administrationService.approve(secondAdministratorId, firstAdministrator.id());
              });
      CompletableFuture<Throwable> secondDecision =
          decisionFuture(
              executor,
              () -> {
                await(startTogether);
                administrationService.approve(firstAdministrator.id(), secondAdministratorId);
              });

      assertThat(firstDecision.get(5, TimeUnit.SECONDS)).isNull();
      assertThat(secondDecision.get(5, TimeUnit.SECONDS)).isNull();
    } finally {
      executor.close();
    }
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

  private int trackAuditCount(UUID actorId, UUID targetId, String trackKey) {
    return jdbcTemplate.queryForObject(
        """
        select count(*)
        from admin_audit_log audit
        join learning_track track on track.id = audit.track_id
        where audit.action = 'TRACK_GRANTED'
          and audit.actor_user_id = ?
          and audit.target_user_id = ?
          and track.key = ?
        """,
        Integer.class,
        actorId,
        targetId,
        trackKey);
  }

  private UUID createDatabaseAdministrator(String email) {
    UUID administratorId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values (?, 'Second administrator', 'ACTIVE')
            returning id
            """,
            UUID.class,
            email);
    jdbcTemplate.update(
        "insert into user_role (user_id, role) values (?, 'ADMIN')", administratorId);
    return administratorId;
  }

  private CompletableFuture<Throwable> decisionFuture(ExecutorService executor, Runnable decision) {
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            decision.run();
            return null;
          } catch (Throwable exception) {
            return exception;
          }
        },
        executor);
  }

  private void assertStillWaiting(CompletableFuture<Throwable> decision) {
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> decision.get(1, TimeUnit.SECONDS))
        .isInstanceOf(TimeoutException.class);
  }

  private static void await(CyclicBarrier barrier) {
    try {
      barrier.await(5, TimeUnit.SECONDS);
    } catch (Exception exception) {
      throw new IllegalStateException("Concurrent decisions did not start together", exception);
    }
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
