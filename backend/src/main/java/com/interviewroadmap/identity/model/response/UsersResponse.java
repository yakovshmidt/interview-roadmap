package com.interviewroadmap.identity.model.response;

import java.util.List;

public record UsersResponse(
    List<UserResponse> users, int page, int size, long totalElements, int totalPages) {

  public UsersResponse {
    users = List.copyOf(users);
  }
}
