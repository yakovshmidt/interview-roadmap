package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.service.AccessRequestDecisionConflictException;
import com.interviewroadmap.identity.service.AccessRequestNotFoundException;
import com.interviewroadmap.identity.service.AdministratorAccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AdminAccessRequestController.class)
public class AdminAccessRequestControllerAdvice {

  @ExceptionHandler(AccessRequestNotFoundException.class)
  ProblemDetail notFound(AccessRequestNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "ACCESS_REQUEST_NOT_FOUND", exception.getMessage());
  }

  @ExceptionHandler(AccessRequestDecisionConflictException.class)
  ProblemDetail conflict(AccessRequestDecisionConflictException exception) {
    return problem(HttpStatus.CONFLICT, "ACCESS_REQUEST_DECISION_CONFLICT", exception.getMessage());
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
