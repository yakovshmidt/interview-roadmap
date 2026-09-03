package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import java.util.UUID;

public final class AccessRequestDecisionConflictException extends RuntimeException {

  public AccessRequestDecisionConflictException(
      UUID requestId, AccessRequestStatus currentStatus, AccessRequestStatus requestedStatus) {
    super(
        "Access request %s is already %s and cannot become %s"
            .formatted(requestId, currentStatus, requestedStatus));
  }
}
