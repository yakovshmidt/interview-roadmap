package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.service.AdministratorAccessDeniedException;
import com.interviewroadmap.identity.service.UserNotFoundException;
import com.interviewroadmap.identity.service.UserStatusConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AdminUserController.class)
public class AdminUserControllerAdvice {

  @ExceptionHandler(UserNotFoundException.class)
  ProblemDetail notFound(UserNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage());
  }

  @ExceptionHandler(UserStatusConflictException.class)
  ProblemDetail conflict(UserStatusConflictException exception) {
    return problem(HttpStatus.CONFLICT, "USER_STATUS_CONFLICT", exception.getMessage());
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
