package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.model.request.RegisterCredentialsRequest;
import com.interviewroadmap.identity.service.LocalCredentialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class LocalRegistrationController {

  private final LocalCredentialService credentialService;

  public LocalRegistrationController(LocalCredentialService credentialService) {
    this.credentialService = credentialService;
  }

  @PostMapping("/registrations")
  @Operation(operationId = "registerWithCredentials", summary = "Create a local account")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Account created"),
    @ApiResponse(responseCode = "400", description = "Registration details are invalid"),
    @ApiResponse(responseCode = "403", description = "CSRF token missing"),
    @ApiResponse(responseCode = "409", description = "Username or email already registered"),
    @ApiResponse(responseCode = "411", description = "Content-Length missing"),
    @ApiResponse(responseCode = "413", description = "Request too large"),
    @ApiResponse(responseCode = "429", description = "Too many attempts")
  })
  public ResponseEntity<Void> register(@Valid @RequestBody RegisterCredentialsRequest request) {
    credentialService.register(request.username(), request.email(), request.password());
    return ResponseEntity.status(201).build();
  }
}
