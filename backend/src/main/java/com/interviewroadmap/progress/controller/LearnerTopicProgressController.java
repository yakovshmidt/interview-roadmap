package com.interviewroadmap.progress.controller;

import com.interviewroadmap.progress.model.TopicProgress;
import com.interviewroadmap.progress.model.response.TopicProgressResponse;
import com.interviewroadmap.progress.service.LearnerTopicProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress")
@SecurityRequirement(name = "sessionCookie")
public class LearnerTopicProgressController {

  private final LearnerTopicProgressService progressService;

  public LearnerTopicProgressController(LearnerTopicProgressService progressService) {
    this.progressService = progressService;
  }

  @GetMapping
  @Operation(operationId = "getTopicProgress", summary = "Get the current learner's topic progress")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Completed checkpoint keys"),
    @ApiResponse(responseCode = "400", description = "Invalid track or topic key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active user session required"),
    @ApiResponse(responseCode = "404", description = "Topic is not accessible")
  })
  public TopicProgressResponse getProgress(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId,
      @PathVariable String trackKey,
      @PathVariable String topicKey) {
    TopicProgress progress = progressService.getProgress(userId, trackKey, topicKey);
    return new TopicProgressResponse(
        progress.completedCheckpointKeys().stream().sorted().toList(),
        progress.requiredCheckpointKeys().stream().sorted().toList());
  }

  @PutMapping("/completion")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "completeTopic",
      summary = "Mark every required topic checkpoint complete")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Every required checkpoint is complete"),
    @ApiResponse(responseCode = "400", description = "Invalid track or topic key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active session and CSRF token required"),
    @ApiResponse(responseCode = "404", description = "Topic is not accessible"),
    @ApiResponse(responseCode = "409", description = "Progress changed concurrently")
  })
  public void markTopicCompleted(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId,
      @PathVariable String trackKey,
      @PathVariable String topicKey) {
    progressService.markTopicCompleted(userId, trackKey, topicKey);
  }

  @DeleteMapping("/completion")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "uncompleteTopic",
      summary = "Mark every required topic checkpoint incomplete")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Every required checkpoint is incomplete"),
    @ApiResponse(responseCode = "400", description = "Invalid track or topic key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active session and CSRF token required"),
    @ApiResponse(responseCode = "404", description = "Topic is not accessible"),
    @ApiResponse(responseCode = "409", description = "Progress changed concurrently")
  })
  public void markTopicIncomplete(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId,
      @PathVariable String trackKey,
      @PathVariable String topicKey) {
    progressService.markTopicIncomplete(userId, trackKey, topicKey);
  }

  @PutMapping("/checkpoints/{checkpointKey}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(operationId = "completeTopicCheckpoint", summary = "Mark a topic checkpoint complete")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Checkpoint is complete"),
    @ApiResponse(responseCode = "400", description = "Invalid track or topic key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active session and CSRF token required"),
    @ApiResponse(responseCode = "404", description = "Topic or checkpoint is not accessible"),
    @ApiResponse(responseCode = "409", description = "Progress changed concurrently")
  })
  public void markCompleted(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId,
      @PathVariable String trackKey,
      @PathVariable String topicKey,
      @PathVariable String checkpointKey) {
    progressService.markCompleted(userId, trackKey, topicKey, checkpointKey);
  }

  @DeleteMapping("/checkpoints/{checkpointKey}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "uncompleteTopicCheckpoint",
      summary = "Mark a topic checkpoint incomplete")
  @SecurityRequirement(name = "csrfToken")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Checkpoint is incomplete"),
    @ApiResponse(responseCode = "400", description = "Invalid track or topic key"),
    @ApiResponse(responseCode = "401", description = "No authenticated session"),
    @ApiResponse(responseCode = "403", description = "Active session and CSRF token required"),
    @ApiResponse(responseCode = "404", description = "Topic or checkpoint is not accessible")
  })
  public void markIncomplete(
      @AuthenticationPrincipal(expression = "authenticatedUser.id") UUID userId,
      @PathVariable String trackKey,
      @PathVariable String topicKey,
      @PathVariable String checkpointKey) {
    progressService.markIncomplete(userId, trackKey, topicKey, checkpointKey);
  }
}
