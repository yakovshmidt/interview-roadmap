package com.interviewroadmap.identity.service.mapper;

import com.interviewroadmap.identity.model.entity.AccessRequestSummary;
import com.interviewroadmap.identity.model.response.AccessRequestResponse;
import com.interviewroadmap.identity.model.response.AccessRequestsResponse;
import java.util.List;

public final class AccessRequestResponseMapper {

  public AccessRequestsResponse toResponse(List<AccessRequestSummary> requests) {
    return new AccessRequestsResponse(requests.stream().map(this::toResponse).toList());
  }

  private AccessRequestResponse toResponse(AccessRequestSummary request) {
    return new AccessRequestResponse(
        request.requestId(),
        request.userId(),
        request.email(),
        request.displayName(),
        request.status(),
        request.requestedAt());
  }
}
