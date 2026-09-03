package com.interviewroadmap.releases.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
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
class AdminReleaseAssignmentApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final JdbcTemplate jdbcTemplate;
  private final MockMvc mockMvc;

  @Autowired
  AdminReleaseAssignmentApplicationTest(
      JdbcTemplate jdbcTemplate, WebApplicationContext applicationContext) {
    this.jdbcTemplate = jdbcTemplate;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void assignsPublishedReleaseOnceWithScheduledAvailability() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("assigned", "ACTIVE", "USER");
    UUID releaseId = createRelease(administrator.id(), "PUBLISHED");
    grantAlgorithms(learnerId, administrator.id());
    Instant availableFrom = Instant.parse("2026-10-01T08:00:00Z");

    performAssignment(learnerId, releaseId, availableFrom, administrator)
        .andExpect(status().isNoContent());
    performAssignment(learnerId, releaseId, availableFrom, administrator)
        .andExpect(status().isNoContent());

    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from release_assignment
                where user_id = ?
                  and release_id = ?
                  and available_from = cast(? as timestamptz)
                  and status = 'ACTIVE'
                  and assigned_by = ?
                """,
                Integer.class,
                learnerId,
                releaseId,
                availableFrom.toString(),
                administrator.id()))
        .isOne();
  }

  @Test
  void assignsImmediatelyWhenAvailabilityIsOmitted() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("immediate", "ACTIVE", "USER");
    UUID releaseId = createRelease(administrator.id(), "PUBLISHED");
    grantAlgorithms(learnerId, administrator.id());
    Instant beforeRequest = Instant.now();

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/release-assignments", learnerId)
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"releaseId\":\"" + releaseId + "\"}"))
        .andExpect(status().isNoContent());

    Instant availableFrom =
        jdbcTemplate.queryForObject(
            "select available_from from release_assignment where user_id = ?",
            Instant.class,
            learnerId);
    assertThat(availableFrom).isBetween(beforeRequest, Instant.now());
  }

  @Test
  void rejectsAssignmentWithoutAnActiveTrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("no-grant", "ACTIVE", "USER");
    UUID releaseId = createRelease(administrator.id(), "PUBLISHED");

    performAssignment(learnerId, releaseId, null, administrator)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("RELEASE_ASSIGNMENT_CONFLICT"));
    assertThat(assignmentCount(learnerId)).isZero();
  }

  @Test
  void rejectsAssignmentWithAnExpiredTrackGrant() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("expired-grant", "ACTIVE", "USER");
    UUID releaseId = createRelease(administrator.id(), "PUBLISHED");
    grantAlgorithms(learnerId, administrator.id(), "2000-01-01T00:00:00Z");

    performAssignment(learnerId, releaseId, null, administrator)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("RELEASE_ASSIGNMENT_CONFLICT"));
    assertThat(assignmentCount(learnerId)).isZero();
  }

  @Test
  void rejectsAssignmentToAnInactiveUser() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("pending", "PENDING", "USER");
    UUID releaseId = createRelease(administrator.id(), "PUBLISHED");

    performAssignment(learnerId, releaseId, null, administrator)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("RELEASE_ASSIGNMENT_CONFLICT"));
    assertThat(assignmentCount(learnerId)).isZero();
  }

  @Test
  void hidesDraftReleaseFromAssignment() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("draft", "ACTIVE", "USER");
    UUID releaseId = createRelease(administrator.id(), "DRAFT");
    grantAlgorithms(learnerId, administrator.id());

    performAssignment(learnerId, releaseId, null, administrator)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("RELEASE_NOT_FOUND"));
    assertThat(assignmentCount(learnerId)).isZero();
  }

  @Test
  void rejectsMissingReleaseId() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("invalid", "ACTIVE", "USER");

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/release-assignments", learnerId)
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_RELEASE_ASSIGNMENT"));
  }

  @Test
  void requiresCsrfForAReleaseAssignment() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID learnerId = createUser("csrf", "ACTIVE", "USER");
    UUID releaseId = createRelease(administrator.id(), "PUBLISHED");
    grantAlgorithms(learnerId, administrator.id());

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/release-assignments", learnerId)
                .with(authentication(sessionAuthentication(administrator)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"releaseId\":\"" + releaseId + "\"}"))
        .andExpect(status().isForbidden());
    assertThat(assignmentCount(learnerId)).isZero();
  }

  @Test
  void exposesReleaseAssignmentInLocalOpenApi() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/release-assignments'].post.operationId")
                .value("assignRelease"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/release-assignments'].post.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/release-assignments'].post.security[0].csrfToken")
                .isArray())
        .andExpect(
            jsonPath("$.components.schemas.AssignReleaseRequest.required[0]").value("releaseId"));
  }

  private org.springframework.test.web.servlet.ResultActions performAssignment(
      UUID learnerId,
      UUID releaseId,
      @Nullable Instant availableFrom,
      AuthenticatedUser administrator)
      throws Exception {
    String availability =
        availableFrom == null ? "" : ",\"availableFrom\":\"" + availableFrom + "\"";
    return mockMvc.perform(
        post("/api/v1/admin/users/{userId}/release-assignments", learnerId)
            .with(authentication(sessionAuthentication(administrator)))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"releaseId\":\"" + releaseId + "\"" + availability + "}"));
  }

  private AuthenticatedUser administrator() {
    UUID id = createUser("administrator-" + UUID.randomUUID(), "ACTIVE", "ADMIN");
    return new AuthenticatedUser(id, AppUserStatus.ACTIVE);
  }

  private UUID createUser(String prefix, String status, String role) {
    UUID userId =
        jdbcTemplate.queryForObject(
            """
            insert into app_user (email, display_name, status)
            values (?, 'Release assignment test user', ?)
            returning id
            """,
            UUID.class,
            prefix + "-" + UUID.randomUUID() + "@example.com",
            status);
    jdbcTemplate.update("insert into user_role (user_id, role) values (?, ?)", userId, role);
    return userId;
  }

  private UUID createRelease(UUID administratorId, String status) {
    return jdbcTemplate.queryForObject(
        """
        insert into content_release (
          track_id,
          key,
          version_number,
          title,
          description,
          status,
          assignment_policy,
          created_by,
          published_at
        ) values (
          (select id from learning_track where key = 'algorithms'),
          ?,
          1,
          'Algorithms test release',
          'Release used by the assignment integration test.',
          ?,
          'MANUAL',
          ?,
          case when ? = 'DRAFT' then null else current_timestamp end
        )
        returning id
        """,
        UUID.class,
        "test-release-" + UUID.randomUUID(),
        status,
        administratorId,
        status);
  }

  private void grantAlgorithms(UUID userId, UUID administratorId) {
    grantAlgorithms(userId, administratorId, null);
  }

  private void grantAlgorithms(UUID userId, UUID administratorId, @Nullable String expiresAt) {
    jdbcTemplate.update(
        """
        insert into track_grant (
          user_id, track_id, status, granted_by, granted_at, expires_at
        )
        select
          ?,
          id,
          'ACTIVE',
          ?,
          coalesce(cast(? as timestamptz) - interval '1 day', current_timestamp),
          cast(? as timestamptz)
        from learning_track
        where key = 'algorithms'
        """,
        userId,
        administratorId,
        expiresAt,
        expiresAt);
  }

  private int assignmentCount(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select count(*) from release_assignment where user_id = ?", Integer.class, userId);
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }
}
