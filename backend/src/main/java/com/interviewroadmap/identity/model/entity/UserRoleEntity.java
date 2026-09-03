package com.interviewroadmap.identity.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "user_role")
@IdClass(UserRoleId.class)
public class UserRoleEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Id
  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private UserRole role;

  protected UserRoleEntity() {}

  public static UserRoleEntity user(UUID userId) {
    return create(userId, UserRole.USER);
  }

  public static UserRoleEntity administrator(UUID userId) {
    return create(userId, UserRole.ADMIN);
  }

  private static UserRoleEntity create(UUID userId, UserRole role) {
    UserRoleEntity userRole = new UserRoleEntity();
    userRole.userId = userId;
    userRole.role = role;
    return userRole;
  }
}
