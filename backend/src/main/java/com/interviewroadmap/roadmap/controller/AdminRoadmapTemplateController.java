package com.interviewroadmap.roadmap.controller;

import com.interviewroadmap.identity.security.RoadmapUserPrincipal;
import com.interviewroadmap.roadmap.mapper.RoadmapResponseMapper;
import com.interviewroadmap.roadmap.mapper.RoadmapTemplateResponseMapper;
import com.interviewroadmap.roadmap.model.request.ApplyRoadmapTemplateRequest;
import com.interviewroadmap.roadmap.model.request.SaveRoadmapTemplateRequest;
import com.interviewroadmap.roadmap.model.response.RoadmapResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapTemplateListResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapTemplateResponse;
import com.interviewroadmap.roadmap.service.RoadmapTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "sessionCookie")
public class AdminRoadmapTemplateController {

  private final RoadmapTemplateService templateService;
  private final RoadmapTemplateResponseMapper templateMapper;
  private final RoadmapResponseMapper roadmapMapper;

  public AdminRoadmapTemplateController(
      RoadmapTemplateService templateService,
      RoadmapTemplateResponseMapper templateMapper,
      RoadmapResponseMapper roadmapMapper) {
    this.templateService = templateService;
    this.templateMapper = templateMapper;
    this.roadmapMapper = roadmapMapper;
  }

  @GetMapping("/roadmap-templates")
  @Operation(operationId = "listRoadmapTemplates", summary = "List roadmap templates")
  public RoadmapTemplateListResponse list(
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return templateMapper.toListResponse(
        templateService.list(administrator.authenticatedUser().id()));
  }

  @GetMapping("/roadmap-templates/{templateId}")
  @Operation(operationId = "getRoadmapTemplate", summary = "Get a roadmap template")
  public RoadmapTemplateResponse get(
      @PathVariable UUID templateId, @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return templateMapper.toResponse(
        templateService.get(templateId, administrator.authenticatedUser().id()));
  }

  @PostMapping("/roadmap-templates")
  @ResponseStatus(HttpStatus.CREATED)
  @SecurityRequirement(name = "csrfToken")
  @Operation(operationId = "createRoadmapTemplate", summary = "Create a roadmap template")
  public RoadmapTemplateResponse create(
      @RequestBody @Nullable SaveRoadmapTemplateRequest request,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return templateMapper.toResponse(
        templateService.create(request, administrator.authenticatedUser().id()));
  }

  @PutMapping("/roadmap-templates/{templateId}")
  @SecurityRequirement(name = "csrfToken")
  @Operation(operationId = "updateRoadmapTemplate", summary = "Replace a roadmap template")
  public RoadmapTemplateResponse update(
      @PathVariable UUID templateId,
      @RequestBody @Nullable SaveRoadmapTemplateRequest request,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return templateMapper.toResponse(
        templateService.update(templateId, request, administrator.authenticatedUser().id()));
  }

  @DeleteMapping("/roadmap-templates/{templateId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @SecurityRequirement(name = "csrfToken")
  @Operation(operationId = "deleteRoadmapTemplate", summary = "Delete a roadmap template")
  public void delete(
      @PathVariable UUID templateId,
      @RequestParam long expectedVersion,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    templateService.delete(templateId, expectedVersion, administrator.authenticatedUser().id());
  }

  @PostMapping("/users/{userId}/roadmap-template")
  @SecurityRequirement(name = "csrfToken")
  @Operation(operationId = "applyRoadmapTemplate", summary = "Apply a roadmap template to a user")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Template applied"),
    @ApiResponse(responseCode = "400", description = "Invalid template request"),
    @ApiResponse(responseCode = "403", description = "Administrator access required"),
    @ApiResponse(responseCode = "404", description = "User, template, or active track not found"),
    @ApiResponse(
        responseCode = "409",
        description = "User is inactive, or the roadmap or template changed concurrently")
  })
  public RoadmapResponse apply(
      @PathVariable UUID userId,
      @RequestBody @Nullable ApplyRoadmapTemplateRequest request,
      @AuthenticationPrincipal RoadmapUserPrincipal administrator) {
    return roadmapMapper.toResponse(
        templateService.apply(
            userId,
            request == null ? null : request.templateId(),
            request == null ? null : request.expectedTemplateVersion(),
            request == null ? null : request.expectedRoadmapVersion(),
            administrator.authenticatedUser().id()));
  }
}
