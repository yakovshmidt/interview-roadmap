package com.interviewroadmap.roadmap.controller;

import com.interviewroadmap.catalog.service.ActiveTrackNotFoundException;
import com.interviewroadmap.identity.service.AdministratorAccessDeniedException;
import com.interviewroadmap.identity.service.UserNotFoundException;
import com.interviewroadmap.identity.service.UserTrackGrantConflictException;
import com.interviewroadmap.roadmap.service.ConcurrentRoadmapTemplateUpdateException;
import com.interviewroadmap.roadmap.service.ConcurrentRoadmapUpdateException;
import com.interviewroadmap.roadmap.service.InvalidRoadmapException;
import com.interviewroadmap.roadmap.service.InvalidRoadmapTemplateException;
import com.interviewroadmap.roadmap.service.RoadmapTemplateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(
    assignableTypes = {
      AdminRoadmapController.class,
      AdminRoadmapTemplateController.class,
      LearnerRoadmapController.class
    })
public class RoadmapControllerAdvice {

  @ExceptionHandler(UserNotFoundException.class)
  ProblemDetail notFound(UserNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage());
  }

  @ExceptionHandler({UserTrackGrantConflictException.class})
  ProblemDetail inactive(UserTrackGrantConflictException exception) {
    return problem(HttpStatus.CONFLICT, "USER_NOT_ACTIVE", exception.getMessage());
  }

  @ExceptionHandler(InvalidRoadmapException.class)
  ProblemDetail invalidRoadmap(InvalidRoadmapException exception) {
    return problem(HttpStatus.BAD_REQUEST, exception.code(), exception.getMessage());
  }

  @ExceptionHandler(ConcurrentRoadmapUpdateException.class)
  ProblemDetail concurrentUpdate(ConcurrentRoadmapUpdateException exception) {
    return problem(HttpStatus.CONFLICT, "ROADMAP_CONCURRENT_UPDATE", exception.getMessage());
  }

  @ExceptionHandler(ConcurrentRoadmapTemplateUpdateException.class)
  ProblemDetail concurrentTemplateUpdate(ConcurrentRoadmapTemplateUpdateException exception) {
    return problem(
        HttpStatus.CONFLICT, "ROADMAP_TEMPLATE_CONCURRENT_UPDATE", exception.getMessage());
  }

  @ExceptionHandler(InvalidRoadmapTemplateException.class)
  ProblemDetail invalidTemplate(InvalidRoadmapTemplateException exception) {
    return problem(HttpStatus.BAD_REQUEST, "ROADMAP_TEMPLATE_INVALID", exception.getMessage());
  }

  @ExceptionHandler(RoadmapTemplateNotFoundException.class)
  ProblemDetail templateNotFound(RoadmapTemplateNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "ROADMAP_TEMPLATE_NOT_FOUND", exception.getMessage());
  }

  @ExceptionHandler(ActiveTrackNotFoundException.class)
  ProblemDetail trackNotFound(ActiveTrackNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", exception.getMessage());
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
