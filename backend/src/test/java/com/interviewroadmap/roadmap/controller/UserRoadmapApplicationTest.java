package com.interviewroadmap.roadmap.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.GoogleLoginService;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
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
import org.springframework.test.web.servlet.ResultActions;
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
      "ADMINISTRATOR_EMAILS=roadmap-admin@example.com"
    })
@ActiveProfiles({"local", "oauth"})
class UserRoadmapApplicationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  private final GoogleLoginService googleLoginService;
  private final JdbcTemplate jdbcTemplate;
  private final DataSource dataSource;
  private final MockMvc mockMvc;

  @Autowired
  UserRoadmapApplicationTest(
      GoogleLoginService googleLoginService,
      JdbcTemplate jdbcTemplate,
      DataSource dataSource,
      WebApplicationContext applicationContext) {
    this.googleLoginService = googleLoginService;
    this.jdbcTemplate = jdbcTemplate;
    this.dataSource = dataSource;
    this.mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void listsAndAppliesTheSeededFaangTemplateAtomically() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("template-apply");

    String templateId =
        mockMvc
            .perform(
                get("/api/v1/admin/roadmap-templates")
                    .with(authentication(sessionAuthentication(administrator))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.templates[0].name").value("FAANG preparation"))
            .andExpect(jsonPath("$.templates[0].trackCount").value(5))
            .andReturn()
            .getResponse()
            .getContentAsString()
            .replaceFirst(".*\\\"id\\\":\\\"([^\\\"]+).*", "$1");

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/roadmap-template", learner.id())
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"templateId":"%s","expectedTemplateVersion":0,"expectedRoadmapVersion":0}
                    """
                        .formatted(templateId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1))
        .andExpect(jsonPath("$.edges.length()").value(5))
        .andExpect(jsonPath("$.startTrackKeys[0]").value("algorithms"))
        .andExpect(jsonPath("$.endTrackKeys[0]").value("job-search"));

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ? and status = 'ACTIVE'",
                Integer.class,
                learner.id()))
        .isEqualTo(5);
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*) from admin_audit_log
                where action = 'ROADMAP_TEMPLATE_APPLIED'
                  and target_user_id = ?
                  and roadmap_template_id = cast(? as uuid)
                  and roadmap_template_version = 0
                """,
                Integer.class,
                learner.id(),
                templateId))
        .isOne();
  }

  @Test
  void rejectsAStaleTemplateVersionWithoutChangingLearnerAccess() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("stale-template-apply");

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/roadmap-template", learner.id())
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "templateId":"77f328cc-6f95-4e35-8827-96a156c50867",
                      "expectedTemplateVersion":99,
                      "expectedRoadmapVersion":0
                    }
                    """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ROADMAP_TEMPLATE_CONCURRENT_UPDATE"));

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from track_grant where user_id = ? and status = 'ACTIVE'",
                Integer.class,
                learner.id()))
        .isZero();
  }

  @Test
  void createsUpdatesAndDeletesARoadmapTemplateWithVersionChecks() throws Exception {
    AuthenticatedUser administrator = administrator();
    String request =
        """
        {
          "name":"Focused algorithms",
          "description":"A compact algorithms-only template.",
          "trackKeys":["algorithms"],
          "edges":[],
          "nodes":[{"trackKey":"algorithms","x":100,"y":120}],
          "startTrackKeys":["algorithms"],
          "endTrackKeys":["algorithms"]
        }
        """;
    String body =
        mockMvc
            .perform(
                post("/api/v1/admin/roadmap-templates")
                    .with(authentication(sessionAuthentication(administrator)))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(request))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.version").value(0))
            .andExpect(jsonPath("$.trackKeys[0]").value("algorithms"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String templateId = body.replaceFirst(".*\\\"id\\\":\\\"([^\\\"]+).*", "$1");

    mockMvc
        .perform(
            get("/api/v1/admin/roadmap-templates/{templateId}", templateId)
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Focused algorithms"))
        .andExpect(jsonPath("$.nodes[0].trackKey").value("algorithms"));

    mockMvc
        .perform(
            put("/api/v1/admin/roadmap-templates/{templateId}", templateId)
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(request.replaceFirst("\\{", "{\\\"expectedVersion\\\":0,")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));

    mockMvc
        .perform(
            delete("/api/v1/admin/roadmap-templates/{templateId}", templateId)
                .param("expectedVersion", "0")
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf()))
        .andExpect(status().isConflict());

    mockMvc
        .perform(
            delete("/api/v1/admin/roadmap-templates/{templateId}", templateId)
                .param("expectedVersion", "1")
                .with(authentication(sessionAuthentication(administrator)))
                .with(csrf()))
        .andExpect(status().isNoContent());

    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*) from admin_audit_log
                where roadmap_template_id = cast(? as uuid)
                  and action in (
                    'ROADMAP_TEMPLATE_CREATED',
                    'ROADMAP_TEMPLATE_UPDATED',
                    'ROADMAP_TEMPLATE_DELETED'
                  )
                """,
                Integer.class,
                templateId))
        .isEqualTo(3);
  }

  @Test
  void concurrentTemplateUpdateAndDeleteCannotBothCommitAtTheSameVersion() throws Exception {
    AuthenticatedUser administrator = administrator();
    String createRequest =
        """
        {
          "name":"Concurrent template",
          "description":"Exercises template compare and swap.",
          "trackKeys":["algorithms"],
          "edges":[],
          "nodes":[{"trackKey":"algorithms","x":100,"y":120}],
          "startTrackKeys":["algorithms"],
          "endTrackKeys":["algorithms"]
        }
        """;
    String body =
        mockMvc
            .perform(
                post("/api/v1/admin/roadmap-templates")
                    .with(authentication(sessionAuthentication(administrator)))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createRequest))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    UUID templateId = UUID.fromString(body.replaceFirst(".*\\\"id\\\":\\\"([^\\\"]+).*", "$1"));
    String updateRequest = createRequest.replaceFirst("\\{", "{\\\"expectedVersion\\\":0,");

    try (ExecutorService executor = Executors.newFixedThreadPool(2);
        var lockConnection = dataSource.getConnection();
        var lock =
            lockConnection.prepareStatement(
                "select version from roadmap_template where id = ? for update")) {
      lockConnection.setAutoCommit(false);
      lock.setObject(1, templateId);
      try (var result = lock.executeQuery()) {
        assertThat(result.next()).isTrue();
      }

      CompletableFuture<Integer> update =
          CompletableFuture.supplyAsync(
              () ->
                  templateMutationStatus(
                      put("/api/v1/admin/roadmap-templates/{templateId}", templateId)
                          .content(updateRequest),
                      administrator),
              executor);
      CompletableFuture<Integer> delete =
          CompletableFuture.supplyAsync(
              () ->
                  templateMutationStatus(
                      delete("/api/v1/admin/roadmap-templates/{templateId}", templateId)
                          .param("expectedVersion", "0"),
                      administrator),
              executor);

      awaitBlockedTemplateVersionClaims(2);
      lockConnection.commit();

      List<Integer> statuses =
          List.of(update.get(5, TimeUnit.SECONDS), delete.get(5, TimeUnit.SECONDS));
      assertThat(statuses.stream().filter(value -> value >= 200 && value < 300).count()).isOne();
      assertThat(statuses.stream().filter(value -> value == 404 || value == 409).count()).isOne();
    }
  }

  @Test
  void protectsRoadmapTemplateReadsAndMutations() throws Exception {
    AuthenticatedUser learner = learner("template-security");
    AuthenticatedUser administrator = administrator();

    mockMvc
        .perform(
            get("/api/v1/admin/roadmap-templates")
                .with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(
            post("/api/v1/admin/users/{userId}/roadmap-template", learner.id())
                .with(authentication(sessionAuthentication(administrator)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "templateId":"77f328cc-6f95-4e35-8827-96a156c50867",
                      "expectedRoadmapVersion":0
                    }
                    """))
        .andExpect(status().isForbidden());
  }

  @Test
  void replacesAndReturnsAPersonalRoadmapDag() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("configured");
    grantAllTracks(learner.id(), administrator.id());

    replace(learner.id(), defaultGraph(), administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1))
        .andExpect(jsonPath("$.edges.length()").value(5))
        .andExpect(jsonPath("$.edges[0].fromTrackKey").value("algorithms"))
        .andExpect(jsonPath("$.edges[0].toTrackKey").value("system-design"))
        .andExpect(jsonPath("$.edges[4].fromTrackKey").value("cv"))
        .andExpect(jsonPath("$.edges[4].toTrackKey").value("job-search"));

    mockMvc
        .perform(get("/api/v1/learn/roadmap").with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.edges.length()").value(5))
        .andExpect(jsonPath("$.edges[1].fromTrackKey").value("system-design"))
        .andExpect(jsonPath("$.edges[1].toTrackKey").value("behavioral"))
        .andExpect(jsonPath("$.edges[2].fromTrackKey").value("system-design"))
        .andExpect(jsonPath("$.edges[2].toTrackKey").value("cv"));

    assertThat(edgeCount(learner.id())).isEqualTo(5);
    assertThat(
            jdbcTemplate.queryForObject(
                """
                select count(*)
                from admin_audit_log
                where action = 'ROADMAP_UPDATED'
                  and actor_user_id = ?
                  and target_user_id = ?
                """,
                Integer.class,
                administrator.id(),
                learner.id()))
        .isOne();
  }

  @Test
  void supportsASequentialPathAndIndependentTracksWithoutSpecialFlags() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("sequential");
    grant(learner.id(), "behavioral", administrator.id());
    grant(learner.id(), "cv", administrator.id());
    grant(learner.id(), "job-search", administrator.id());

    replace(
            learner.id(),
            """
            {"edges":[
              {"fromTrackKey":"behavioral","toTrackKey":"cv"},
              {"fromTrackKey":"cv","toTrackKey":"job-search"}
            ]}
            """,
            administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.edges.length()").value(2));
  }

  @Test
  void persistsStartAndEndAsTerminalNodesInsteadOfTrackRoles() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("terminal-nodes");
    grant(learner.id(), "algorithms", administrator.id());
    grant(learner.id(), "cv", administrator.id());

    replace(
            learner.id(),
            """
            {
              "edges":[],
              "startTrackKeys":["algorithms","cv"],
              "endTrackKeys":["algorithms","cv"]
            }
            """,
            administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.startTrackKeys.length()").value(2))
        .andExpect(jsonPath("$.endTrackKeys.length()").value(2));

    mockMvc
        .perform(get("/api/v1/learn/roadmap").with(authentication(sessionAuthentication(learner))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.startTrackKeys[0]").value("algorithms"))
        .andExpect(jsonPath("$.startTrackKeys[1]").value("cv"))
        .andExpect(jsonPath("$.endTrackKeys[0]").value("algorithms"))
        .andExpect(jsonPath("$.endTrackKeys[1]").value("cv"));

    assertThat(terminalEdgeCount(learner.id())).isEqualTo(4);
  }

  @Test
  void roundTripsAnEmptyRoadmapForALearnerWithoutGrantedTracks() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("empty-roadmap");

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/roadmap", learner.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(0))
        .andExpect(jsonPath("$.edges.length()").value(0))
        .andExpect(jsonPath("$.nodes.length()").value(0))
        .andExpect(jsonPath("$.startTrackKeys.length()").value(0))
        .andExpect(jsonPath("$.endTrackKeys.length()").value(0));

    replace(
            learner.id(),
            """
            {
              "expectedVersion":0,
              "edges":[],
              "nodes":[],
              "startTrackKeys":[],
              "endTrackKeys":[]
            }
            """,
            administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1))
        .andExpect(jsonPath("$.startTrackKeys.length()").value(0))
        .andExpect(jsonPath("$.endTrackKeys.length()").value(0));
  }

  @Test
  void rejectsTerminalConnectionsThatLeaveATrackOutsideThePath() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("disconnected-terminal");
    grant(learner.id(), "algorithms", administrator.id());
    grant(learner.id(), "cv", administrator.id());

    replace(
            learner.id(),
            """
            {
              "edges":[],
              "startTrackKeys":["algorithms"],
              "endTrackKeys":["cv"]
            }
            """,
            administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROADMAP_ENDPOINTS_REQUIRED"));
  }

  @Test
  void rejectsStartOnANonRootTrackAndEndOnANonLeafTrack() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("terminal-direction");
    grant(learner.id(), "algorithms", administrator.id());
    grant(learner.id(), "cv", administrator.id());

    replace(
            learner.id(),
            """
            {
              "edges":[{"fromTrackKey":"algorithms","toTrackKey":"cv"}],
              "startTrackKeys":["cv"],
              "endTrackKeys":["algorithms"]
            }
            """,
            administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROADMAP_ENDPOINTS_REQUIRED"));
  }

  @Test
  void createsTheDefaultGraphOnRegistrationAndRejectsDisconnectedTerminals() throws Exception {
    AuthenticatedUser administrator = administrator();

    mockMvc
        .perform(
            get("/api/v1/learn/roadmap").with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.edges.length()").value(5));

    replace(
            administrator.id(),
            """
            {
              "edges":[],
              "startTrackKeys":["algorithms"],
              "endTrackKeys":["job-search"]
            }
            """,
            administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROADMAP_ENDPOINTS_REQUIRED"));

    mockMvc
        .perform(
            get("/api/v1/learn/roadmap").with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.edges.length()").value(5));
  }

  @Test
  void preventsAnAdministratorFromManagingAnotherAdministratorsRoadmap() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser otherAdministrator = learner("protected-roadmap-admin");
    jdbcTemplate.update(
        "insert into user_role (user_id, role) values (?, 'ADMIN')", otherAdministrator.id());

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/roadmap", otherAdministrator.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isForbidden());
    replace(otherAdministrator.id(), "{\"edges\":[]}", administrator)
        .andExpect(status().isForbidden());
  }

  @Test
  void persistsCanvasPositionsWithTheRoadmapGraph() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("positioned");
    grant(learner.id(), "algorithms", administrator.id());
    grant(learner.id(), "cv", administrator.id());

    replace(
            learner.id(),
            """
            {
              "edges":[{"fromTrackKey":"algorithms","toTrackKey":"cv"}],
              "nodes":[
                {"trackKey":"algorithms","x":75,"y":90},
                {"trackKey":"cv","x":540,"y":360}
              ]
            }
            """,
            administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nodes[0].trackKey").value("algorithms"))
        .andExpect(jsonPath("$.nodes[0].x").value(75))
        .andExpect(jsonPath("$.nodes[1].trackKey").value("cv"))
        .andExpect(jsonPath("$.nodes[1].y").value(360));

    mockMvc
        .perform(
            get("/api/v1/admin/users/{userId}/roadmap", learner.id())
                .with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nodes[0].x").value(75))
        .andExpect(jsonPath("$.nodes[1].y").value(360));
  }

  @Test
  void rejectsCyclesBeforeReplacingTheExistingGraph() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("cycle");
    grant(learner.id(), "algorithms", administrator.id());
    grant(learner.id(), "system-design", administrator.id());
    replace(
            learner.id(),
            """
            {"edges":[{"fromTrackKey":"algorithms","toTrackKey":"system-design"}]}
            """,
            administrator)
        .andExpect(status().isOk());

    replace(
            learner.id(),
            """
            {"edges":[
              {"fromTrackKey":"algorithms","toTrackKey":"system-design"},
              {"fromTrackKey":"system-design","toTrackKey":"algorithms"}
            ]}
            """,
            administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROADMAP_CYCLE"));

    assertThat(edgeCount(learner.id())).isOne();
  }

  @Test
  void rejectsSelfEdgesDuplicatesAndTracksOutsideTheUsersGrants() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("invalid");
    grant(learner.id(), "algorithms", administrator.id());

    replace(
            learner.id(),
            """
            {"edges":[{"fromTrackKey":"algorithms","toTrackKey":"algorithms"}]}
            """,
            administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_ROADMAP"));

    replace(
            learner.id(),
            """
            {"edges":[
              {"fromTrackKey":"algorithms","toTrackKey":"system-design"}
            ]}
            """,
            administrator)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROADMAP_TRACK_NOT_ACCESSIBLE"));
  }

  @Test
  void allowsAnAdministratorRoadmapAcrossAllActiveTracksWithoutGrants() throws Exception {
    AuthenticatedUser administrator = administrator();

    replace(administrator.id(), defaultGraph(), administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.edges.length()").value(5));
  }

  @Test
  void excludesAnAdministratorsExplicitlyRemovedPersonalTrack() throws Exception {
    AuthenticatedUser administrator = learner("personal-admin");
    jdbcTemplate.update(
        "insert into user_role (user_id, role) values (?, 'ADMIN')", administrator.id());
    revoke(administrator.id(), "system-design", administrator.id());

    mockMvc
        .perform(
            get("/api/v1/learn/roadmap").with(authentication(sessionAuthentication(administrator))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nodes.length()").value(4))
        .andExpect(jsonPath("$.nodes[?(@.trackKey == 'system-design')]").isEmpty())
        .andExpect(jsonPath("$.edges.length()").value(2))
        .andExpect(jsonPath("$.edges[?(@.fromTrackKey == 'system-design')]").isEmpty())
        .andExpect(jsonPath("$.edges[?(@.toTrackKey == 'system-design')]").isEmpty());
  }

  @Test
  void requiresAnAdministratorAndCsrfToReplaceTheGraph() throws Exception {
    AuthenticatedUser administrator = administrator();
    AuthenticatedUser learner = learner("authorization");
    grant(learner.id(), "algorithms", administrator.id());

    mockMvc
        .perform(
            put("/api/v1/admin/users/{userId}/roadmap", learner.id())
                .with(authentication(sessionAuthentication(administrator)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"edges\":[]}"))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(
            put("/api/v1/admin/users/{userId}/roadmap", learner.id())
                .with(authentication(sessionAuthentication(learner)))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"edges\":[]}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void exposesTheRoadmapContractsInLocalOpenApi() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['/api/v1/learn/roadmap'].get.operationId").value("getLearnerRoadmap"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/roadmap'].get.operationId")
                .value("getUserRoadmap"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/roadmap'].put.operationId")
                .value("replaceUserRoadmap"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates'].get.operationId")
                .value("listRoadmapTemplates"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates'].post.operationId")
                .value("createRoadmapTemplate"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates/{templateId}'].get.operationId")
                .value("getRoadmapTemplate"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates/{templateId}'].put.operationId")
                .value("updateRoadmapTemplate"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates/{templateId}'].delete.operationId")
                .value("deleteRoadmapTemplate"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/roadmap-template'].post.operationId")
                .value("applyRoadmapTemplate"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/roadmap-template'].post.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/roadmap-template'].post.security[0].csrfToken")
                .isArray())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates'].post.security[0].sessionCookie")
                .isArray())
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/roadmap-templates'].post.security[0].csrfToken")
                .isArray())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/roadmap-template'].post.responses['404'].description")
                .value("User, template, or active track not found"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/roadmap-template'].post.responses['409'].description")
                .value("User is inactive, or the roadmap or template changed concurrently"))
        .andExpect(
            jsonPath("$.paths['/api/v1/admin/users/{userId}/roadmap'].put.security.length()")
                .value(1))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/admin/users/{userId}/roadmap'].put.responses['409'].description")
                .value("User is not active or the roadmap changed concurrently"))
        .andExpect(jsonPath("$.components.schemas.ReplaceRoadmapRequest").exists())
        .andExpect(jsonPath("$.components.schemas.RoadmapResponse").exists())
        .andExpect(jsonPath("$.components.schemas.ApplyRoadmapTemplateRequest").exists())
        .andExpect(jsonPath("$.components.schemas.SaveRoadmapTemplateRequest").exists())
        .andExpect(jsonPath("$.components.schemas.RoadmapTemplateResponse").exists());
  }

  @Test
  void compareAndSwapRejectsOneOfTwoConcurrentGraphReplacements() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID userId = learner("concurrent").id();
    grant(userId, "algorithms", administrator.id());
    grant(userId, "system-design", administrator.id());

    try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
      try (var lockConnection = dataSource.getConnection();
          var lock =
              lockConnection.prepareStatement(
                  "select version from user_roadmap where user_id = ? for update")) {
        lockConnection.setAutoCommit(false);
        lock.setObject(1, userId);
        try (var ignored = lock.executeQuery()) {
          assertThat(ignored.next()).isTrue();
        }

        CompletableFuture<Integer> forward =
            replaceAsync(
                executor,
                userId,
                """
                {"edges":[{"fromTrackKey":"algorithms","toTrackKey":"system-design"}]}
                """,
                administrator);
        CompletableFuture<Integer> reverse =
            replaceAsync(
                executor,
                userId,
                """
                {"edges":[{"fromTrackKey":"system-design","toTrackKey":"algorithms"}]}
                """,
                administrator);

        awaitBlockedVersionClaims(2);
        lockConnection.commit();

        assertThat(List.of(forward.get(5, TimeUnit.SECONDS), reverse.get(5, TimeUnit.SECONDS)))
            .containsExactlyInAnyOrder(200, 409);
      }
      assertThat(edgeCount(userId)).isOne();
      assertThat(
              jdbcTemplate.queryForObject(
                  "select version from user_roadmap where user_id = ?", Long.class, userId))
          .isOne();
      assertThat(
              jdbcTemplate.queryForObject(
                  "select count(*) from admin_audit_log where action = 'ROADMAP_UPDATED' and target_user_id = ?",
                  Integer.class,
                  userId))
          .isOne();
    }
  }

  @Test
  void rejectsASequentialWriteBasedOnAnOlderVersion() throws Exception {
    AuthenticatedUser administrator = administrator();
    UUID userId = learner("stale-editor").id();
    grant(userId, "algorithms", administrator.id());
    grant(userId, "system-design", administrator.id());

    replaceWithVersion(
            userId,
            0,
            """
            {"edges":[{"fromTrackKey":"algorithms","toTrackKey":"system-design"}]}
            """,
            administrator)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));

    replaceWithVersion(
            userId,
            0,
            "{\"edges\":[{\"fromTrackKey\":\"algorithms\",\"toTrackKey\":\"system-design\"}]}",
            administrator)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ROADMAP_CONCURRENT_UPDATE"));

    assertThat(edgeCount(userId)).isOne();
  }

  private CompletableFuture<Integer> replaceAsync(
      ExecutorService executor, UUID userId, String request, AuthenticatedUser administrator) {
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            return replace(userId, request, administrator).andReturn().getResponse().getStatus();
          } catch (Exception exception) {
            throw new CompletionException(exception);
          }
        },
        executor);
  }

  private int templateMutationStatus(
      org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
      AuthenticatedUser administrator) {
    try {
      return mockMvc
          .perform(
              request
                  .with(authentication(sessionAuthentication(administrator)))
                  .with(csrf())
                  .contentType(MediaType.APPLICATION_JSON))
          .andReturn()
          .getResponse()
          .getStatus();
    } catch (Exception exception) {
      throw new CompletionException(exception);
    }
  }

  private void awaitBlockedTemplateVersionClaims(int expected) throws InterruptedException {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
    while (System.nanoTime() < deadline) {
      Integer blocked =
          jdbcTemplate.queryForObject(
              """
              select count(*)
              from pg_stat_activity
              where datname = current_database()
                and (query like 'update roadmap_template%' or query like 'delete from roadmap_template%')
                and wait_event_type = 'Lock'
              """,
              Integer.class);
      if (blocked != null && blocked >= expected) {
        return;
      }
      Thread.sleep(25);
    }
    throw new IllegalStateException("Concurrent template mutations did not reach version claim");
  }

  private void awaitBlockedVersionClaims(int expected) throws InterruptedException {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
    while (System.nanoTime() < deadline) {
      Integer blocked =
          jdbcTemplate.queryForObject(
              """
              select count(*)
              from pg_stat_activity
              where datname = current_database()
                and query like 'update user_roadmap%'
                and wait_event_type = 'Lock'
              """,
              Integer.class);
      if (blocked != null && blocked >= expected) {
        return;
      }
      Thread.sleep(25);
    }
    throw new IllegalStateException("Concurrent roadmap replacements did not reach version claim");
  }

  private ResultActions replace(UUID userId, String request, AuthenticatedUser administrator)
      throws Exception {
    long expectedVersion =
        jdbcTemplate.queryForObject(
            "select version from user_roadmap where user_id = ?", Long.class, userId);
    return replaceWithVersion(userId, expectedVersion, request, administrator);
  }

  private ResultActions replaceWithVersion(
      UUID userId, long expectedVersion, String request, AuthenticatedUser administrator)
      throws Exception {
    String versionedRequest =
        request.replaceFirst("\\{", "{\"expectedVersion\":" + expectedVersion + ",");
    return mockMvc.perform(
        put("/api/v1/admin/users/{userId}/roadmap", userId)
            .with(authentication(sessionAuthentication(administrator)))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(versionedRequest));
  }

  private void grantAllTracks(UUID userId, UUID administratorId) {
    for (String trackKey :
        List.of("algorithms", "system-design", "behavioral", "cv", "job-search")) {
      grant(userId, trackKey, administratorId);
    }
  }

  private void grant(UUID userId, String trackKey, UUID administratorId) {
    jdbcTemplate.update(
        """
        insert into track_grant (
          user_id, track_id, status, granted_by, granted_at, revoked_at
        )
        select ?, track.id, 'ACTIVE', ?, ?, null
        from track
        where track.key = ?
        """,
        userId,
        administratorId,
        Timestamp.from(Instant.parse("2026-09-10T08:00:00Z")),
        trackKey);
  }

  private void revoke(UUID userId, String trackKey, UUID administratorId) {
    Instant changedAt = Instant.parse("2026-09-10T08:00:00Z");
    jdbcTemplate.update(
        """
        insert into track_grant (
          user_id, track_id, status, granted_by, granted_at, revoked_at
        )
        select ?, track.id, 'REVOKED', ?, ?, ?
        from track
        where track.key = ?
        """,
        userId,
        administratorId,
        Timestamp.from(changedAt),
        Timestamp.from(changedAt),
        trackKey);
  }

  private int edgeCount(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select count(*) from user_roadmap_edge where user_id = ?", Integer.class, userId);
  }

  private int terminalEdgeCount(UUID userId) {
    return jdbcTemplate.queryForObject(
        "select count(*) from user_roadmap_terminal_edge where user_id = ?", Integer.class, userId);
  }

  private AuthenticatedUser administrator() {
    return authenticate(
        "roadmap-administrator-subject", "roadmap-admin@example.com", "Roadmap Administrator");
  }

  private AuthenticatedUser learner(String key) {
    AuthenticatedUser learner =
        authenticate(key + "-subject", key + "@example.com", "Learner " + key);
    assertThat(learner.status()).isEqualTo(AppUserStatus.ACTIVE);
    return learner;
  }

  private AuthenticatedUser authenticate(String subject, String email, String displayName) {
    return googleLoginService.authenticate(
        GoogleIdentity.verified(
            "https://accounts.google.com", subject, email, true, displayName, null),
        Instant.parse("2026-09-10T08:00:00Z"));
  }

  private TestingAuthenticationToken sessionAuthentication(AuthenticatedUser user) {
    OidcUser delegate = mock();
    when(delegate.getAuthorities()).thenReturn(List.of());
    ProvisionedOidcUser principal = new ProvisionedOidcUser(delegate, user);
    return new TestingAuthenticationToken(principal, null, principal.getAuthorities());
  }

  private static String defaultGraph() {
    return """
        {"edges":[
          {"fromTrackKey":"algorithms","toTrackKey":"system-design"},
          {"fromTrackKey":"system-design","toTrackKey":"behavioral"},
          {"fromTrackKey":"system-design","toTrackKey":"cv"},
          {"fromTrackKey":"behavioral","toTrackKey":"job-search"},
          {"fromTrackKey":"cv","toTrackKey":"job-search"}
        ]}
        """;
  }
}
