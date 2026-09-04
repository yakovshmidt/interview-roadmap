package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.request.GrantTrackRequest;
import com.interviewroadmap.identity.model.response.TrackGrantOptionsResponse;
import com.interviewroadmap.identity.model.response.UsersResponse;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.identity.service.UserAdministrationService;
import com.interviewroadmap.identity.service.mapper.TrackGrantResponseMapper;
import com.interviewroadmap.identity.service.mapper.UserResponseMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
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
  @Operation(operationId = "listTrackGrants", summary = "List active tracks and grant state")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Active tracks and grant state"),
    @ApiResponse(responseCode = "403", description = "Active administrator session required"),
    @ApiResponse(responseCode = "404", description = "User not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public TrackGrantOptionsResponse listTrackGrants(
      @PathVariable UUID userId, @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    return trackGrantResponseMapper.toResponse(
        trackGrantService.listOptions(userId, administrator.authenticatedUser().id()));
  }

  @PostMapping("/{userId}/track-grants")
  @Operation(operationId = "grantTrack", summary = "Grant a learning track to an active user")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Track granted or already active"),
    @ApiResponse(responseCode = "400", description = "Invalid track key"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "User or active track not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public ResponseEntity<Void> grantTrack(
      @PathVariable UUID userId,
      @RequestBody GrantTrackRequest request,
      @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    trackGrantService.grant(userId, request.trackKey(), administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{userId}/track-grants/{trackKey}")
  @Operation(operationId = "revokeTrack", summary = "Revoke a learning track from an active user")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Track revoked or already absent"),
    @ApiResponse(responseCode = "400", description = "Invalid track key"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "User or active track not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public ResponseEntity<Void> revokeTrack(
      @PathVariable UUID userId,
      @PathVariable String trackKey,
      @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    trackGrantService.revoke(userId, trackKey, administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }

  @GetMapping
  @Operation(operationId = "listUsers", summary = "List users by status")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Matching users"),
    @ApiResponse(responseCode = "403", description = "Active administrator session required")
  })
  public UsersResponse list(@RequestParam(defaultValue = "PENDING") AppUserStatus status) {
    return responseMapper.toResponse(administrationService.list(status));
  }

  @PostMapping("/{userId}/approve")
  @Operation(operationId = "approveUser", summary = "Approve a pending user")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Approved or already active"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "User not found"),
    @ApiResponse(responseCode = "409", description = "User has a conflicting status")
  })
  public ResponseEntity<Void> approve(
      @PathVariable UUID userId, @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    administrationService.approve(userId, administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{userId}/reject")
  @Operation(operationId = "rejectUser", summary = "Reject a pending user")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Rejected or already rejected"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "User not found"),
    @ApiResponse(responseCode = "409", description = "User has a conflicting status")
  })
  public ResponseEntity<Void> reject(
      @PathVariable UUID userId, @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    administrationService.reject(userId, administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }
}
