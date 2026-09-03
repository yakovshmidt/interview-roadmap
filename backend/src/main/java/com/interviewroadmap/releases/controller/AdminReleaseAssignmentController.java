package com.interviewroadmap.releases.controller;

import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.releases.model.request.AssignReleaseRequest;
import com.interviewroadmap.releases.service.ReleaseAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users/{userId}/release-assignments")
@SecurityRequirement(name = "sessionCookie")
public class AdminReleaseAssignmentController {

  private final ReleaseAssignmentService assignmentService;

  public AdminReleaseAssignmentController(ReleaseAssignmentService assignmentService) {
    this.assignmentService = assignmentService;
  }

  @PostMapping
  @Operation(operationId = "assignRelease", summary = "Assign a published release to a user")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Release assigned or already active"),
    @ApiResponse(responseCode = "400", description = "Invalid request"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "Published release not found"),
    @ApiResponse(responseCode = "409", description = "User or assignment state conflicts")
  })
  public ResponseEntity<Void> assign(
      @PathVariable UUID userId,
      @RequestBody AssignReleaseRequest request,
      @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    assignmentService.assign(
        userId,
        request.releaseId(),
        request.availableFrom(),
        administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }
}
