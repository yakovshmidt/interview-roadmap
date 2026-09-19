package com.interviewroadmap.identity.service.mapper;

import com.interviewroadmap.identity.model.entity.UserPage;
import com.interviewroadmap.identity.model.entity.UserSummary;
import com.interviewroadmap.identity.model.response.UserResponse;
import com.interviewroadmap.identity.model.response.UsersResponse;

public final class UserResponseMapper {

  public UsersResponse toResponse(UserPage page) {
    return new UsersResponse(
        page.users().stream().map(this::toResponse).toList(),
        page.page(),
        page.size(),
        page.totalElements(),
        page.totalPages());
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
