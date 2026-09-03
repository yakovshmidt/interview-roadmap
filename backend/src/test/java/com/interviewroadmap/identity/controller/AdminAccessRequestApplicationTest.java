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

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.AccessRequestAdministrationService;
import com.interviewroadmap.identity.service.AccessRequestDecisionConflictException;
import com.interviewroadmap.identity.service.GoogleLoginService;
import java.sql.Connection;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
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
class AdminAccessRequestApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final GoogleLoginService googleLoginService;
  private final AccessRequestAdministrationService administrationService;
  private final JdbcTemplate jdbcTemplate;
  private final DataSource dataSource;
  private final MockMvc mockMvc;

  @Autowired
  AdminAccessRequestApplicationTest(
      GoogleLoginService googleLoginService,
      AccessRequestAdministrationService administrationService,
      JdbcTemplate jdbcTemplate,
      DataSource dataSource,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.administrationService = administrationService;
    this.jdbcTemplate = jdbcTemplate;
    this.dataSource = dataSource;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void listsPendingRequestsForAnActiveAdministrator() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("list");
    UUID requestId = requestId(learner.id());

    mockMvc
        .perform(
            get("/api/v1/admin/access-requests")
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.requests[*].requestId", hasItem(requestId.toString())))
        .andExpect(jsonPath("$.requests[*].email", hasItem("list@example.com")))
        .andExpect(jsonPath("$.requests[*].status", hasItem("PENDING")));
  }

  @Test
  void deniesTheAdminApiToANonAdministrator() throws Exception {
    AuthenticatedUser learner = pendingLearner("denied");
    jdbcTemplate.update("update app_user set status = 'ACTIVE' where id = ?", learner.id());

    mockMvc
        .perform(
            get("/api/v1/admin/access-requests")
                .with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());
  }

  @Test
  void approvesOnceAndRejectsAConflictingDecision() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("approve");
    UUID requestId = requestId(learner.id());

    performDecision(requestId, "approve", administrator).andExpect(status().isNoContent());
    performDecision(requestId, "approve", administrator).andExpect(status().isNoContent());

    assertThat(userStatus(learner.id())).isEqualTo("ACTIVE");
    assertThat(requestStatus(requestId)).isEqualTo("APPROVED");
    assertThat(requestResolver(requestId)).isEqualTo(administrator.id());
    assertThat(auditCount("ACCESS_REQUEST_APPROVED", administrator.id(), learner.id())).isOne();

    performDecision(requestId, "reject", administrator)
        .andExpect(status().isConflict())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("ACCESS_REQUEST_DECISION_CONFLICT"));
    assertThat(auditCount("ACCESS_REQUEST_APPROVED", administrator.id(), learner.id())).isOne();
  }

  @Test
  void rejectsOnceAndApprovingARejectedRequestConflicts() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("reject");
    UUID requestId = requestId(learner.id());

    performDecision(requestId, "reject", administrator).andExpect(status().isNoContent());
    performDecision(requestId, "reject", administrator).andExpect(status().isNoContent());

    assertThat(userStatus(learner.id())).isEqualTo("REJECTED");
    assertThat(requestStatus(requestId)).isEqualTo("REJECTED");
    assertThat(auditCount("ACCESS_REQUEST_REJECTED", administrator.id(), learner.id())).isOne();

    performDecision(requestId, "approve", administrator).andExpect(status().isConflict());
    assertThat(auditCount("ACCESS_REQUEST_REJECTED", administrator.id(), learner.id())).isOne();
  }

  @Test
  void serializesConcurrentOppositeDecisions() throws Exception {
    AuthenticatedUser firstAdministrator = administrator();
    UUID secondAdministratorId = createDatabaseAdministrator("second-admin@example.com");
    AuthenticatedUser learner = pendingLearner("concurrent-decision");
    UUID requestId = requestId(learner.id());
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
              executor, () -> administrationService.approve(requestId, firstAdministrator.id()));
      CompletableFuture<Throwable> rejection =
          decisionFuture(
              executor, () -> administrationService.reject(requestId, secondAdministratorId));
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
          .isInstanceOf(AccessRequestDecisionConflictException.class);
    } finally {
      executor.close();
    }

    String finalRequestStatus = requestStatus(requestId);
    assertThat(finalRequestStatus).isIn("APPROVED", "REJECTED");
    assertThat(userStatus(learner.id()))
        .isEqualTo(finalRequestStatus.equals("APPROVED") ? "ACTIVE" : "REJECTED");
    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from admin_audit_log where target_user_id = ?",
                Integer.class,
                learner.id()))
        .isOne();
  }

  @Test
  void requiresCsrfForAStateChangingDecision() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = pendingLearner("csrf");
    UUID requestId = requestId(learner.id());

    mockMvc
        .perform(
            post("/api/v1/admin/access-requests/{requestId}/approve", requestId)
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isForbidden());

    assertThat(userStatus(learner.id())).isEqualTo("PENDING");
    assertThat(requestStatus(requestId)).isEqualTo("PENDING");
  }

  @Test
  void returnsNotFoundForAnUnknownRequest() throws Exception {
    AuthenticatedUser administrator = administrator();

    performDecision(UUID.randomUUID(), "approve", administrator)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ACCESS_REQUEST_NOT_FOUND"));
  }

  @Test
  void exposesTheAdminContractInLocalOpenApi() throws Exception {
    mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());

    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/access-requests'].get.operationId")
                .value("listAccessRequests"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/access-requests'].get.responses['200']").exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/access-requests/{requestId}/approve'].post.operationId")
                .value("approveAccessRequest"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/access-requests/{requestId}/approve'].post.responses['204']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/access-requests/{requestId}/approve'].post.responses['409']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/access-requests/{requestId}/approve'].post.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/access-requests/{requestId}/approve'].post.security[0].csrfToken")
                .isArray())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/access-requests/{requestId}/reject'].post.operationId")
                .value("rejectAccessRequest"))
        .andExpect(jsonPath("$.components.schemas.AccessRequestsResponse").exists())
        .andExpect(jsonPath("$.components.securitySchemes.csrfToken.name").value("X-CSRF-TOKEN"));
  }

  private org.springframework.test.web.servlet.ResultActions performDecision(
      UUID requestId, String decision, AuthenticatedUser administrator) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/access-requests/{requestId}/{decision}", requestId, decision)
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

  private UUID requestId(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select id from access_request where user_id = ?", UUID.class, userId);
  }

  private String userStatus(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select status from app_user where id = ?", String.class, userId);
  }

  private String requestStatus(UUID requestId) {
    return jdbcTemplate.queryForObject(
        "select status from access_request where id = ?", String.class, requestId);
  }

  private UUID requestResolver(UUID requestId) {
    return jdbcTemplate.queryForObject(
        "select resolved_by from access_request where id = ?", UUID.class, requestId);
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

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
