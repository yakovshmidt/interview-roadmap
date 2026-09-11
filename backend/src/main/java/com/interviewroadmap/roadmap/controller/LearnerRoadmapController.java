package com.interviewroadmap.roadmap.controller;

import com.interviewroadmap.roadmap.mapper.RoadmapResponseMapper;
import com.interviewroadmap.roadmap.model.response.RoadmapResponse;
import com.interviewroadmap.roadmap.service.UserRoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learn/roadmap")
@SecurityRequirement(name = "sessionCookie")
public class LearnerRoadmapController {

  private final UserRoadmapService roadmapService;
  private final RoadmapResponseMapper responseMapper;

  public LearnerRoadmapController(
      UserRoadmapService roadmapService, RoadmapResponseMapper responseMapper) {
    this.roadmapService = roadmapService;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  @Operation(operationId = "getLearnerRoadmap", summary = "Get the current learner's roadmap graph")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Accessible roadmap edges"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active user session required")
  })
  public RoadmapResponse get(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId) {
    return responseMapper.toResponse(roadmapService.get(userId));
  }
}
