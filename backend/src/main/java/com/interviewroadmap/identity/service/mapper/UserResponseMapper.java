package com.interviewroadmap.identity.service.mapper;

import com.interviewroadmap.identity.model.entity.UserSummary;
import com.interviewroadmap.identity.model.response.UserResponse;
import com.interviewroadmap.identity.model.response.UsersResponse;
import java.util.List;

public final class UserResponseMapper {

  public UsersResponse toResponse(List<UserSummary> users) {
    return new UsersResponse(users.stream().map(this::toResponse).toList());
  }

  private UserResponse toResponse(UserSummary user) {
    return new UserResponse(
        user.userId(),
        user.email(),
        user.emailVerified(),
        user.displayName(),
        user.status(),
        user.createdAt(),
        user.administrator());
  }
}
