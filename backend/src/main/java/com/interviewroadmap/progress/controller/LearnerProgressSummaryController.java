package com.interviewroadmap.progress.controller;

import com.interviewroadmap.progress.model.ProgressSummary;
import com.interviewroadmap.progress.model.response.ProgressSummaryResponse;
import com.interviewroadmap.progress.model.response.TopicProgressSummaryResponse;
import com.interviewroadmap.progress.model.response.TrackProgressResponse;
import com.interviewroadmap.progress.service.LearnerProgressSummaryService;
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
@RequestMapping("/api/v1/learn/progress")
@SecurityRequirement(name = "sessionCookie")
public class LearnerProgressSummaryController {

  private final LearnerProgressSummaryService progressService;

  public LearnerProgressSummaryController(LearnerProgressSummaryService progressService) {
    this.progressService = progressService;
  }

  @GetMapping
  @Operation(operationId = "getLearnerProgressSummary", summary = "Get roadmap progress totals")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Overall and per-track topic progress"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active user session required")
  })
  public ProgressSummaryResponse getSummary(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId) {
    ProgressSummary progress = progressService.getSummary(userId);
    return new ProgressSummaryResponse(
        progress.completedTopics(),
        progress.totalTopics(),
        progress.tracks().stream()
            .map(
                track ->
                    new TrackProgressResponse(
                        track.trackKey(),
                        track.completedTopics(),
                        track.totalTopics(),
                        track.topics().stream()
                            .map(
                                topic ->
                                    new TopicProgressSummaryResponse(
                                        topic.topicKey(), topic.state()))
                            .toList()))
            .toList());
  }
}
