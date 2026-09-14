package com.interviewroadmap.identity.service;

import com.interviewroadmap.catalog.model.entity.TrackReference;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import com.interviewroadmap.identity.model.entity.TrackGrantOption;
import com.interviewroadmap.identity.model.entity.TrackGrantStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.TrackGrantRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    AppUserEntity administrator = requireActiveAdministrator(administratorId);
    AppUserEntity user = requireActiveUser(userId);
    requireAdministratorTargetOwnership(userId, administratorId);

    TrackReference track = trackLookupService.requireActive(trackKey);
    TrackGrantId grantId = new TrackGrantId(userId, track.id());
    TrackGrantEntity grant = grantRepository.findById(grantId).orElse(null);
    if (grant != null && grant.status() == TrackGrantStatus.ACTIVE) {
      return;
    }

    if (grant == null) {
      grant = TrackGrantEntity.manual(userId, track.id(), administratorId, clock.instant());
    } else {
      grant.reactivate(administratorId, clock.instant());
    }
    grantRepository.save(grant);
    auditLogRepository.save(AdminAuditLogEntity.trackGranted(administrator, user, track.id()));
  }

  @Transactional(readOnly = true)
  public List<TrackGrantOption> listOptions(UUID userId, UUID administratorId) {
    requireActiveAdministrator(administratorId);
    requireActiveUser(userId);
    boolean targetIsAdministrator = roleRepository.existsByUserIdAndRole(userId, UserRole.ADMIN);
    if (targetIsAdministrator && !userId.equals(administratorId)) {
      throw new AdministratorAccessDeniedException();
    }
    Set<UUID> grantedTrackIds = new HashSet<>(grantRepository.findAccessibleTrackIds(userId));
    Set<UUID> excludedTrackIds =
        Set.copyOf(grantRepository.findPersonalRoadmapExcludedTrackIds(userId));
    return trackLookupService.listActive().stream()
        .map(
            track ->
                new TrackGrantOption(
                    track.key(),
                    track.title(),
                    grantedTrackIds.contains(track.id())
                        || (targetIsAdministrator && !excludedTrackIds.contains(track.id()))))
        .toList();
  }

  @Transactional
  public void revoke(UUID userId, @Nullable String trackKey, UUID administratorId) {
    validateTrackKey(trackKey);
    AppUserEntity administrator = requireActiveAdministrator(administratorId);
    AppUserEntity user = requireActiveUser(userId);
    requireAdministratorTargetOwnership(userId, administratorId);
    TrackReference track = trackLookupService.requireActive(trackKey);
    if (roleRepository.existsByUserIdAndRole(userId, UserRole.ADMIN)) {
      int changed =
          grantRepository.excludeFromPersonalRoadmap(
              userId, track.id(), administratorId, clock.instant());
      if (changed > 0) {
        auditLogRepository.save(AdminAuditLogEntity.trackRevoked(administrator, user, track.id()));
      }
      return;
    }
    TrackGrantEntity grant =
        grantRepository.findById(new TrackGrantId(userId, track.id())).orElse(null);
    if (grant == null || grant.status() == TrackGrantStatus.REVOKED) {
      return;
    }
    grant.revoke(clock.instant());
    grantRepository.save(grant);
    auditLogRepository.save(AdminAuditLogEntity.trackRevoked(administrator, user, track.id()));
  }

  private AppUserEntity requireActiveAdministrator(UUID administratorId) {
    return userRepository
        .findById(administratorId)
        .filter(user -> user.status() == AppUserStatus.ACTIVE)
        .filter(user -> roleRepository.existsByUserIdAndRole(administratorId, UserRole.ADMIN))
        .orElseThrow(AdministratorAccessDeniedException::new);
  }

  private AppUserEntity requireActiveUser(UUID userId) {
    AppUserEntity user =
        userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    if (user.status() != AppUserStatus.ACTIVE) {
      throw new UserTrackGrantConflictException(userId, user.status());
    }
    return user;
  }

  private void requireAdministratorTargetOwnership(UUID userId, UUID administratorId) {
    if (!userId.equals(administratorId)
        && roleRepository.existsByUserIdAndRole(userId, UserRole.ADMIN)) {
      throw new AdministratorAccessDeniedException();
    }
  }

  private static void validateTrackKey(@Nullable String trackKey) {
    if (trackKey == null || trackKey.length() > 100 || !TRACK_KEY.matcher(trackKey).matches()) {
      throw new InvalidTrackGrantRequestException();
    }
  }
}
