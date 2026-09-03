package com.interviewroadmap.identity.model.response;

import java.util.List;

public record UsersResponse(List<UserResponse> users) {

  public UsersResponse {
    users = List.copyOf(users);
  }
}
