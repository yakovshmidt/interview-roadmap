package com.interviewroadmap.identity.service;

import com.interviewroadmap.catalog.model.entity.LearningTrackReference;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import com.interviewroadmap.identity.model.entity.TrackGrantStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.TrackGrantRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

public class TrackGrantService {

  private static final Pattern TRACK_KEY = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

  private final AppUserRepository userRepository;
  private final UserRoleRepository roleRepository;
  private final TrackGrantRepository grantRepository;
  private final AdminAuditLogRepository auditLogRepository;
  private final TrackLookupService trackLookupService;
  private final Clock clock;

  public TrackGrantService(
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      TrackGrantRepository grantRepository,
      AdminAuditLogRepository auditLogRepository,
      TrackLookupService trackLookupService,
      Clock clock) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.grantRepository = grantRepository;
    this.auditLogRepository = auditLogRepository;
    this.trackLookupService = trackLookupService;
    this.clock = clock;
  }

  @Transactional
  public void grant(UUID userId, @Nullable String trackKey, UUID administratorId) {
    validateTrackKey(trackKey);
    GrantContext context = lockGrantContext(userId, administratorId);
    AppUserEntity user = context.user();
    if (user.status() != AppUserStatus.ACTIVE) {
      throw new UserTrackGrantConflictException(userId, user.status());
    }

    LearningTrackReference track = trackLookupService.lockActive(trackKey);
    TrackGrantId grantId = new TrackGrantId(userId, track.id());
    if (grantRepository
        .findById(grantId)
        .filter(grant -> grant.status() == TrackGrantStatus.ACTIVE)
        .isPresent()) {
      return;
    }

    grantRepository.save(
        TrackGrantEntity.manual(userId, track.id(), administratorId, clock.instant()));
    auditLogRepository.save(
        AdminAuditLogEntity.trackGranted(context.administrator(), user, track.id()));
  }

  private GrantContext lockGrantContext(UUID userId, UUID administratorId) {
    List<AppUserEntity> lockedUsers =
        userRepository.findAllByIdForUpdate(List.of(administratorId, userId));
    AppUserEntity administrator =
        findById(lockedUsers, administratorId)
            .filter(user -> user.status() == AppUserStatus.ACTIVE)
            .filter(user -> roleRepository.existsByUserIdAndRole(administratorId, UserRole.ADMIN))
            .orElseThrow(AdministratorAccessDeniedException::new);
    AppUserEntity user =
        findById(lockedUsers, userId).orElseThrow(() -> new UserNotFoundException(userId));
    return new GrantContext(administrator, user);
  }

  private static Optional<AppUserEntity> findById(List<AppUserEntity> users, UUID id) {
    return users.stream().filter(user -> user.persistedId().equals(id)).findFirst();
  }

  private static void validateTrackKey(@Nullable String trackKey) {
    if (trackKey == null || trackKey.length() > 100 || !TRACK_KEY.matcher(trackKey).matches()) {
      throw new InvalidTrackGrantRequestException();
    }
  }

  private record GrantContext(AppUserEntity administrator, AppUserEntity user) {}
}
