package com.interviewroadmap.identity.controller;

import com.interviewroadmap.identity.service.LocalCredentialRegistrationConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = LocalRegistrationController.class)
class LocalRegistrationControllerAdvice {

  @ExceptionHandler({
    LocalCredentialRegistrationConflictException.class,
    DataIntegrityViolationException.class
  })
  ProblemDetail conflict() {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT, "The username or email is already registered.");
    problem.setTitle("Registration conflict");
    problem.setProperty("code", "credentials_unavailable");
    return problem;
  }
}
