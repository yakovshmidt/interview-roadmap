package com.interviewroadmap.releases.controller;

import com.interviewroadmap.identity.service.AdministratorAccessDeniedException;
import com.interviewroadmap.releases.service.InvalidReleaseAssignmentRequestException;
import com.interviewroadmap.releases.service.PublishedReleaseNotFoundException;
import com.interviewroadmap.releases.service.ReleaseAssignmentConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AdminReleaseAssignmentController.class)
public class AdminReleaseAssignmentControllerAdvice {

  @ExceptionHandler(InvalidReleaseAssignmentRequestException.class)
  ProblemDetail invalidRequest(InvalidReleaseAssignmentRequestException exception) {
    return problem(HttpStatus.BAD_REQUEST, "INVALID_RELEASE_ASSIGNMENT", exception.getMessage());
  }

  @ExceptionHandler(PublishedReleaseNotFoundException.class)
  ProblemDetail notFound(PublishedReleaseNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "RELEASE_NOT_FOUND", exception.getMessage());
  }

  @ExceptionHandler(ReleaseAssignmentConflictException.class)
  ProblemDetail conflict(ReleaseAssignmentConflictException exception) {
    return problem(HttpStatus.CONFLICT, "RELEASE_ASSIGNMENT_CONFLICT", exception.getMessage());
  }

  @ExceptionHandler(AdministratorAccessDeniedException.class)
  ProblemDetail forbidden(AdministratorAccessDeniedException exception) {
    return problem(HttpStatus.FORBIDDEN, "ADMINISTRATOR_ACCESS_REQUIRED", exception.getMessage());
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(status.getReasonPhrase());
    problem.setProperty("code", code);
    return problem;
  }
}
