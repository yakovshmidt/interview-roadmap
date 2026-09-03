package com.interviewroadmap.releases.service;

import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.AdministratorAccessDeniedException;
import com.interviewroadmap.identity.service.TrackAccessService;
import com.interviewroadmap.releases.model.entity.ContentReleaseEntity;
import com.interviewroadmap.releases.model.entity.ContentReleaseStatus;
import com.interviewroadmap.releases.model.entity.ReleaseAssignmentEntity;
import com.interviewroadmap.releases.model.entity.ReleaseAssignmentStatus;
import com.interviewroadmap.releases.repository.ContentReleaseRepository;
import com.interviewroadmap.releases.repository.ReleaseAssignmentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

public class ReleaseAssignmentService {

  private final ContentReleaseRepository releaseRepository;
  private final ReleaseAssignmentRepository assignmentRepository;
  private final AccountAccessService accountAccessService;
  private final TrackAccessService trackAccessService;
  private final Clock clock;

  public ReleaseAssignmentService(
      ContentReleaseRepository releaseRepository,
      ReleaseAssignmentRepository assignmentRepository,
      AccountAccessService accountAccessService,
      TrackAccessService trackAccessService,
      Clock clock) {
    this.releaseRepository = releaseRepository;
    this.assignmentRepository = assignmentRepository;
    this.accountAccessService = accountAccessService;
    this.trackAccessService = trackAccessService;
    this.clock = clock;
  }

  @Transactional
  public void assign(
      UUID userId,
      @Nullable UUID releaseId,
      @Nullable Instant availableFrom,
      UUID administratorId) {
    if (releaseId == null) {
      throw new InvalidReleaseAssignmentRequestException();
    }
    if (!accountAccessService.isActiveAdministrator(administratorId)) {
      throw new AdministratorAccessDeniedException();
    }
    if (!accountAccessService.isActive(userId)) {
      throw new ReleaseAssignmentConflictException("The assigned user must be active");
    }

    ContentReleaseEntity release =
        releaseRepository
            .findByIdAndStatus(releaseId, ContentReleaseStatus.PUBLISHED)
            .orElseThrow(() -> new PublishedReleaseNotFoundException(releaseId));
    if (!trackAccessService.hasActiveGrant(userId, release.trackId())) {
      throw new ReleaseAssignmentConflictException(
          "The assigned user must have an active grant for the release track");
    }

    assignmentRepository
        .findByUserIdAndReleaseId(userId, releaseId)
        .ifPresentOrElse(
            assignment -> requireActive(assignment, releaseId),
            () -> saveAssignment(userId, releaseId, availableFrom, administratorId));
  }

  private void saveAssignment(
      UUID userId, UUID releaseId, @Nullable Instant requestedAvailability, UUID administratorId) {
    Instant assignedAt = clock.instant();
    Instant availableFrom = requestedAvailability == null ? assignedAt : requestedAvailability;
    assignmentRepository.save(
        ReleaseAssignmentEntity.active(
            userId, releaseId, availableFrom, administratorId, assignedAt));
  }

  private static void requireActive(ReleaseAssignmentEntity assignment, UUID releaseId) {
    if (assignment.status() != ReleaseAssignmentStatus.ACTIVE) {
      throw new ReleaseAssignmentConflictException(
          "Release assignment is not active: " + releaseId);
    }
  }
}
