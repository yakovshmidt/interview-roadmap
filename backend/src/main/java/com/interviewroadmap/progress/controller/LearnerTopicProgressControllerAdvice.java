package com.interviewroadmap.progress.controller;

import com.interviewroadmap.catalog.validator.InvalidTopicContentLookupException;
import com.interviewroadmap.progress.service.TopicProgressNotFoundException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = LearnerTopicProgressController.class)
public class LearnerTopicProgressControllerAdvice {

  @ExceptionHandler(InvalidTopicContentLookupException.class)
  ProblemDetail invalidLookup(InvalidTopicContentLookupException exception) {
    return problem(HttpStatus.BAD_REQUEST, "INVALID_TOPIC_LOOKUP", exception.getMessage());
  }

  @ExceptionHandler(TopicProgressNotFoundException.class)
  ProblemDetail notFound() {
    return problem(
        HttpStatus.NOT_FOUND, "TOPIC_PROGRESS_NOT_FOUND", "Topic progress was not found");
  }

  @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
  ProblemDetail conflict() {
    return problem(
        HttpStatus.CONFLICT,
        "TOPIC_PROGRESS_CONFLICT",
        "Topic progress changed concurrently; reload it and try again");
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(status.getReasonPhrase());
    problem.setProperty("code", code);
    return problem;
  }
}
