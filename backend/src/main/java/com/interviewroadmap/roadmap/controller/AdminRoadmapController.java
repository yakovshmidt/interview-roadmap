package com.interviewroadmap.roadmap.controller;

import com.interviewroadmap.identity.security.RoadmapUserPrincipal;
import com.interviewroadmap.roadmap.mapper.RoadmapResponseMapper;
import com.interviewroadmap.roadmap.model.request.ReplaceRoadmapRequest;
import com.interviewroadmap.roadmap.model.response.RoadmapResponse;
import com.interviewroadmap.roadmap.service.UserRoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users/{userId}/roadmap")
@SecurityRequirement(name = "sessionCookie")
public class AdminRoadmapController {

  private final UserRoadmapService roadmapService;
  private final RoadmapResponseMapper responseMapper;

  public AdminRoadmapController(
      UserRoadmapService roadmapService, RoadmapResponseMapper responseMapper) {
    this.roadmapService = roadmapService;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  @Operation(operationId = "getUserRoadmap", summary = "Get a user's roadmap graph")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Current roadmap edges"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(
        responseCode = "403",
        description =
            "Active administrator session required; administrators may edit only their own roadmap"),
    @ApiResponse(responseCode = "404", description = "User not found"),
    @ApiResponse(responseCode = "409", description = "User is not active")
  })
  public RoadmapResponse get(
      @PathVariable UUID userId, @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return responseMapper.toResponse(
        roadmapService.getForAdministration(userId, administrator.authenticatedUser().id()));
  }

  @PutMapping
  @Operation(operationId = "replaceUserRoadmap", summary = "Replace a user's roadmap graph")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Roadmap replaced"),
    @ApiResponse(responseCode = "400", description = "Invalid graph"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(
        responseCode = "403",
        description =
            "Administrator access or CSRF token missing, or another administrator was targeted"),
    @ApiResponse(responseCode = "404", description = "User not found"),
    @ApiResponse(
        responseCode = "409",
        description = "User is not active or the roadmap changed concurrently")
  })
  public RoadmapResponse replace(
      @PathVariable UUID userId,
      @RequestBody @Nullable ReplaceRoadmapRequest request,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return responseMapper.toResponse(
        roadmapService.replace(
            userId,
            request == null ? null : request.expectedVersion(),
            request == null ? null : request.edges(),
            request == null ? null : request.nodes(),
            request == null ? null : request.startTrackKeys(),
            request == null ? null : request.endTrackKeys(),
            administrator.authenticatedUser().id()));
  }
}
