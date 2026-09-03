package com.interviewroadmap.identity.model.response;

import java.util.List;

public record AccessRequestsResponse(List<AccessRequestResponse> requests) {

  public AccessRequestsResponse {
    requests = List.copyOf(requests);
  }
}
