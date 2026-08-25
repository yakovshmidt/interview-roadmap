package com.interviewroadmap.catalog.controller;

import com.interviewroadmap.catalog.mapper.TopicContentPreviewResponseMapper;
import com.interviewroadmap.catalog.model.response.TopicContentPreviewResponse;
import com.interviewroadmap.catalog.service.TopicContentService;
import com.interviewroadmap.catalog.validator.InvalidTopicContentLookupException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("local & !production")
@RestController
@RequestMapping("/api/v1/preview/tracks/{trackKey}/topics/{topicKey}/versions/{versionNumber}")
public class TopicContentPreviewController {

  private final TopicContentService topicContentService;
  private final TopicContentPreviewResponseMapper responseMapper;

  public TopicContentPreviewController(
      TopicContentService topicContentService, TopicContentPreviewResponseMapper responseMapper) {
    this.topicContentService = topicContentService;
    this.responseMapper = responseMapper;
  }

  @GetMapping
  public TopicContentPreviewResponse getTopicContent(
      @PathVariable String trackKey,
      @PathVariable String topicKey,
      @PathVariable int versionNumber) {
    try {
      return topicContentService
          .findContent(trackKey, topicKey, versionNumber)
          .map(responseMapper::toResponse)
          .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    } catch (InvalidTopicContentLookupException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
    }
  }
}
