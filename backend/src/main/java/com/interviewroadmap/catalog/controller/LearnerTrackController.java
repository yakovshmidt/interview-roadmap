package com.interviewroadmap.catalog.controller;

import com.interviewroadmap.catalog.mapper.TopicContentPreviewResponseMapper;
import com.interviewroadmap.catalog.mapper.TrackResponseMapper;
import com.interviewroadmap.catalog.model.response.TopicContentPreviewResponse;
import com.interviewroadmap.catalog.model.response.TracksResponse;
import com.interviewroadmap.catalog.service.LearnerTopicContentService;
import com.interviewroadmap.catalog.service.LearnerTrackService;
import com.interviewroadmap.catalog.validator.InvalidTopicContentLookupException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/learn/tracks")
@SecurityRequirement(name = "sessionCookie")
public class LearnerTrackController {

  private final LearnerTrackService learnerTrackService;
  private final LearnerTopicContentService learnerTopicContentService;
  private final TrackResponseMapper responseMapper;
  private final TopicContentPreviewResponseMapper topicContentResponseMapper;

  public LearnerTrackController(
      LearnerTrackService learnerTrackService,
      LearnerTopicContentService learnerTopicContentService,
      TrackResponseMapper responseMapper,
      TopicContentPreviewResponseMapper topicContentResponseMapper) {
    this.learnerTrackService = learnerTrackService;
    this.learnerTopicContentService = learnerTopicContentService;
    this.responseMapper = responseMapper;
    this.topicContentResponseMapper = topicContentResponseMapper;
  }

  @GetMapping
  @Operation(operationId = "listLearnerTracks", summary = "List the current learner's tracks")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Granted active tracks and topics"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active user session required")
  })
  public TracksResponse list(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId) {
    return responseMapper.toResponse(learnerTrackService.listAccessibleTracks(userId));
  }

  @GetMapping("/{trackKey}/topics/{topicKey}")
  @Operation(operationId = "getLearnerTopicContent", summary = "Get an accessible topic")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Granted active topic content"),
    @ApiResponse(responseCode = "400", description = "Invalid track or topic key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active user session required"),
    @ApiResponse(responseCode = "404", description = "Topic is not accessible")
  })
  public TopicContentPreviewResponse getTopicContent(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId,
      @PathVariable String trackKey,
      @PathVariable String topicKey) {
    try {
      return learnerTopicContentService
          .findAccessibleContent(userId, trackKey, topicKey)
          .map(topicContentResponseMapper::toResponse)
          .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    } catch (InvalidTopicContentLookupException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
    }
  }
}
