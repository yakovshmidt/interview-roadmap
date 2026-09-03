package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import com.interviewroadmap.identity.model.response.AccessRequestsResponse;
import com.interviewroadmap.identity.security.ProvisionedOidcUser;
import com.interviewroadmap.identity.service.AccessRequestAdministrationService;
import com.interviewroadmap.identity.service.mapper.AccessRequestResponseMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/access-requests")
@SecurityRequirement(name = "sessionCookie")
public class AdminAccessRequestController {

  private final AccessRequestAdministrationService administrationService;
  private final AccessRequestResponseMapper responseMapper;

  public AdminAccessRequestController(
      AccessRequestAdministrationService administrationService,
      AccessRequestResponseMapper responseMapper) {
    this.administrationService = administrationService;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  @Operation(operationId = "listAccessRequests", summary = "List access requests by status")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Matching access requests"),
    @ApiResponse(responseCode = "403", description = "Active administrator session required")
  })
  public AccessRequestsResponse list(
      @RequestParam(defaultValue = "PENDING") AccessRequestStatus status) {
    return responseMapper.toResponse(administrationService.list(status));
  }

  @PostMapping("/{requestId}/approve")
  @Operation(operationId = "approveAccessRequest", summary = "Approve a pending access request")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Approved or already approved"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "Access request not found"),
    @ApiResponse(responseCode = "409", description = "Access request already rejected")
  })
  public ResponseEntity<Void> approve(
      @PathVariable UUID requestId, @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    administrationService.approve(requestId, administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{requestId}/reject")
  @Operation(operationId = "rejectAccessRequest", summary = "Reject a pending access request")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Rejected or already rejected"),
    @ApiResponse(responseCode = "403", description = "Administrator access or CSRF token missing"),
    @ApiResponse(responseCode = "404", description = "Access request not found"),
    @ApiResponse(responseCode = "409", description = "Access request already approved")
  })
  public ResponseEntity<Void> reject(
      @PathVariable UUID requestId, @AuthenticationPrincipal ProvisionedOidcUser administrator) {
    administrationService.reject(requestId, administrator.authenticatedUser().id());
    return ResponseEntity.noContent().build();
  }
}
