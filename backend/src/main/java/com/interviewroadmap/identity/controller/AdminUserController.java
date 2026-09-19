package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.request.GrantTrackRequest;
import com.interviewroadmap.identity.model.response.TrackGrantOptionsResponse;
import com.interviewroadmap.identity.model.response.UsersResponse;
import com.interviewroadmap.identity.security.RoadmapUserPrincipal;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.identity.service.UserAdministrationService;
import com.interviewroadmap.identity.service.mapper.TrackGrantResponseMapper;
import com.interviewroadmap.identity.service.mapper.UserResponseMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@SecurityRequirement(name = "sessionCookie")
public class AdminUserController {

  private final UserAdministrationService administrationService;
  private final TrackGrantService trackGrantService;
  private final UserResponseMapper responseMapper;
  private final TrackGrantResponseMapper trackGrantResponseMapper;

  public AdminUserController(
      UserAdministrationService administrationService,
      TrackGrantService trackGrantService,
      UserResponseMapper responseMapper,
      TrackGrantResponseMapper trackGrantResponseMapper) {
    this.administrationService = administrationService;
    this.trackGrantService = trackGrantService;
    this.responseMapper = responseMapper;
    this.trackGrantResponseMapper = trackGrantResponseMapper;
  }

  @GetMapping("/{userId}/track-grants")
  @Operation(
      operationId = "listTrackGrants",
      summary = "List active tracks and roadmap inclusion state")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Active tracks and learner grant or administrator roadmap inclusion state"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(
        responseCode = "403",
        description = "Active administrator session required; other administrators are protected"),
    @ApiResponse(responseCode = "404", description = "User not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public TrackGrantOptionsResponse listTrackGrants(
      @PathVariable UUID userId, @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return trackGrantResponseMapper.toResponse(
        trackGrantService.listOptions(userId, administrator.authenticatedUser().id()));
  }

  @PostMapping("/{userId}/track-grants")
  @Operation(
      operationId = "grantTrack",
      summary = "Grant a learner track or include an administrator's personal track")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(
        responseCode = "204",
        description =
            "Learner access is granted or the track is included in the administrator's personal roadmap"),
    @ApiResponse(responseCode = "400", description = "Invalid track key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(
        responseCode = "403",
        description =
            "Administrator access or CSRF token missing, or another administrator was targeted"),
    @ApiResponse(responseCode = "404", description = "User or active track not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public ResponseEntity<Void> grantTrack(
      @PathVariable UUID userId,
      @RequestBody GrantTrackRequest request,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    trackGrantService.grant(userId, request.trackKey(), administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{userId}/track-grants/{trackKey}")
  @Operation(
      operationId = "revokeTrack",
      summary = "Revoke a learner track or remove an administrator's personal track")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(
        responseCode = "204",
        description =
            "Learner access is revoked or the track is removed from the administrator's personal roadmap"),
    @ApiResponse(responseCode = "400", description = "Invalid track key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(
        responseCode = "403",
        description =
            "Administrator access or CSRF token missing, or another administrator was targeted"),
    @ApiResponse(responseCode = "404", description = "User or active track not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public ResponseEntity<Void> revokeTrack(
      @PathVariable UUID userId,
      @PathVariable String trackKey,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    trackGrantService.revoke(userId, trackKey, administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }

  @GetMapping
  @Operation(operationId = "listUsers", summary = "List registered users and administrators")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Registered users and administrators"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active administrator session required")
  })
  public UsersResponse list(
      @RequestParam(defaultValue = "") String search,
      @RequestParam(required = false) @Nullable Boolean administrator,
      @RequestParam(required = false) @Nullable AppUserStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "createdAt") String sort,
      @RequestParam(defaultValue = "DESC") Sort.Direction direction,
      @AuthenticationPrincipal RoadmapUserPrincipal principal) {
    if (page < 0 || size < 1 || size > 100 || search.length() > 200) {
      throw new IllegalArgumentException("Invalid user search parameters");
    }
    return responseMapper.toResponse(
        administrationService.search(search, administrator, status, page, size, sort, direction));
  }
}
