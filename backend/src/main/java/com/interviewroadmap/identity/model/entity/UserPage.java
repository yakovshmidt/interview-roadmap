package com.interviewroadmap.identity.model.entity;

import java.util.List;

public record UserPage(
    List<UserSummary> users, int page, int size, long totalElements, int totalPages) {

  public UserPage {
    users = List.copyOf(users);
  }
}
