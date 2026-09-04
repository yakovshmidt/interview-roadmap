package com.interviewroadmap.catalog.controller;

import com.interviewroadmap.catalog.mapper.TrackResponseMapper;
import com.interviewroadmap.catalog.model.response.TracksResponse;
import com.interviewroadmap.catalog.service.LearnerTrackService;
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
@RequestMapping("/api/v1/learn/tracks")
@SecurityRequirement(name = "sessionCookie")
public class LearnerTrackController {

  private final LearnerTrackService learnerTrackService;
  private final TrackResponseMapper responseMapper;

  public LearnerTrackController(
      LearnerTrackService learnerTrackService, TrackResponseMapper responseMapper) {
    this.learnerTrackService = learnerTrackService;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  @Operation(operationId = "listLearnerTracks", summary = "List the current learner's tracks")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Granted active tracks and topics"),
    @ApiResponse(responseCode = "403", description = "Active user session required")
  })
  public TracksResponse list(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId) {
    return responseMapper.toResponse(learnerTrackService.listAccessibleTracks(userId));
  }
}
