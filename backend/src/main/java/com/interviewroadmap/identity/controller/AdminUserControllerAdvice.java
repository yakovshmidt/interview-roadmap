package com.interviewroadmap.identity.controller;

import com.interviewroadmap.catalog.service.ActiveTrackNotFoundException;
import com.interviewroadmap.identity.service.AdministratorAccessDeniedException;
import com.interviewroadmap.identity.service.InvalidTrackGrantRequestException;
import com.interviewroadmap.identity.service.UserNotFoundException;
import com.interviewroadmap.identity.service.UserStatusConflictException;
import com.interviewroadmap.identity.service.UserTrackGrantConflictException;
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

  @ExceptionHandler(InvalidTrackGrantRequestException.class)
  ProblemDetail invalidTrackGrant(InvalidTrackGrantRequestException exception) {
    return problem(HttpStatus.BAD_REQUEST, "INVALID_TRACK_KEY", exception.getMessage());
  }

  @ExceptionHandler(ActiveTrackNotFoundException.class)
  ProblemDetail trackNotFound(ActiveTrackNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", exception.getMessage());
  }

  @ExceptionHandler(UserTrackGrantConflictException.class)
  ProblemDetail trackGrantConflict(UserTrackGrantConflictException exception) {
    return problem(HttpStatus.CONFLICT, "USER_NOT_ACTIVE", exception.getMessage());
  }

  @ExceptionHandler(AdministratorAccessDeniedException.class)
  ProblemDetail forbidden(AdministratorAccessDeniedException exception) {
    return problem(HttpStatus.FORBIDDEN, "ADMINISTRATOR_ACCESS_REQUIRED", exception.getMessage());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ProblemDetail invalidSearch(IllegalArgumentException exception) {
    return problem(HttpStatus.BAD_REQUEST, "INVALID_USER_SEARCH", exception.getMessage());
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(status.getReasonPhrase());
    problem.setProperty("code", code);
    return problem;
  }
}
