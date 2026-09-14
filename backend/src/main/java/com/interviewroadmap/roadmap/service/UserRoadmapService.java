package com.interviewroadmap.roadmap.service;

import com.interviewroadmap.catalog.model.entity.TrackReference;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.model.RoadmapUserAccess;
import com.interviewroadmap.identity.service.RoadmapIdentityService;
import com.interviewroadmap.roadmap.model.RoadmapEdge;
import com.interviewroadmap.roadmap.model.RoadmapGraph;
import com.interviewroadmap.roadmap.model.RoadmapNodePosition;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapNodePositionEntity;
import com.interviewroadmap.roadmap.model.request.RoadmapEdgeRequest;
import com.interviewroadmap.roadmap.model.request.RoadmapNodePositionRequest;
import com.interviewroadmap.roadmap.repository.UserRoadmapEdgeRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapNodePositionRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapRepository;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

public class UserRoadmapService {

  private static final Pattern TRACK_KEY = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
  private static final List<RoadmapEdge> DEFAULT_EDGES =
      List.of(
          new RoadmapEdge("algorithms", "system-design"),
          new RoadmapEdge("system-design", "behavioral"),
          new RoadmapEdge("system-design", "cv"),
          new RoadmapEdge("behavioral", "job-search"),
          new RoadmapEdge("cv", "job-search"));

  private final RoadmapIdentityService identityService;
  private final TrackLookupService trackLookupService;
  private final UserRoadmapEdgeRepository edgeRepository;
  private final UserRoadmapNodePositionRepository positionRepository;
  private final UserRoadmapRepository roadmapRepository;

  public UserRoadmapService(
      RoadmapIdentityService identityService,
      TrackLookupService trackLookupService,
      UserRoadmapEdgeRepository edgeRepository,
      UserRoadmapNodePositionRepository positionRepository,
      UserRoadmapRepository roadmapRepository) {
    this.identityService = identityService;
    this.trackLookupService = trackLookupService;
    this.edgeRepository = edgeRepository;
    this.positionRepository = positionRepository;
    this.roadmapRepository = roadmapRepository;
  }

  @Transactional(readOnly = true)
  public RoadmapGraph get(UUID userId) {
    List<TrackReference> accessibleTracks = accessibleTracks(userId);
    long version =
        roadmapRepository
            .findById(userId)
            .orElseThrow(() -> new IllegalStateException("Roadmap configuration is missing"))
            .version();
    Map<UUID, TrackReference> trackById =
        accessibleTracks.stream()
            .collect(Collectors.toMap(TrackReference::id, track -> track, (left, right) -> left));
    Map<UUID, Integer> positionById = new HashMap<>();
    for (int position = 0; position < accessibleTracks.size(); position++) {
      positionById.put(accessibleTracks.get(position).id(), position);
    }

    List<RoadmapEdge> edges =
        edgeRepository.findAllByUserId(userId).stream()
            .filter(
                edge ->
                    trackById.containsKey(edge.predecessorTrackId())
                        && trackById.containsKey(edge.successorTrackId()))
            .sorted(
                Comparator.comparingInt(
                        (UserRoadmapEdgeEntity edge) -> positionById.get(edge.predecessorTrackId()))
                    .thenComparingInt(edge -> positionById.get(edge.successorTrackId())))
            .map(
                edge ->
                    new RoadmapEdge(
                        trackById.get(edge.predecessorTrackId()).key(),
                        trackById.get(edge.successorTrackId()).key()))
            .toList();
    List<RoadmapNodePosition> nodes =
        positionRepository.findAllByUserId(userId).stream()
            .filter(position -> trackById.containsKey(position.trackId()))
            .sorted(Comparator.comparingInt(position -> positionById.get(position.trackId())))
            .map(
                position ->
                    new RoadmapNodePosition(
                        trackById.get(position.trackId()).key(), position.x(), position.y()))
            .toList();
    return new RoadmapGraph(version, edges, nodes);
  }

  @Transactional(readOnly = true)
  public RoadmapGraph getForAdministration(UUID userId, UUID administratorId) {
    identityService.requireRoadmapManagementAccess(userId, administratorId);
    return get(userId);
  }

  @Transactional
  public void initializeDefault(UUID userId) {
    roadmapRepository.saveAndFlush(UserRoadmapEntity.create(userId));
    Map<String, TrackReference> trackByKey =
        trackLookupService.listActive().stream()
            .collect(Collectors.toMap(TrackReference::key, track -> track));
    edgeRepository.saveAll(
        DEFAULT_EDGES.stream()
            .filter(
                edge ->
                    trackByKey.containsKey(edge.fromTrackKey())
                        && trackByKey.containsKey(edge.toTrackKey()))
            .map(
                edge ->
                    UserRoadmapEdgeEntity.create(
                        userId,
                        trackByKey.get(edge.fromTrackKey()).id(),
                        trackByKey.get(edge.toTrackKey()).id()))
            .toList());
    List<TrackReference> activeTracks = trackLookupService.listActive();
    List<UserRoadmapNodePositionEntity> defaultPositions = new ArrayList<>();
    for (int index = 0; index < activeTracks.size(); index++) {
      TrackReference track = activeTracks.get(index);
      int[] coordinates = defaultPosition(track.key(), index);
      defaultPositions.add(
          UserRoadmapNodePositionEntity.create(userId, track.id(), coordinates[0], coordinates[1]));
    }
    positionRepository.saveAll(defaultPositions);
  }

  @Transactional
  public RoadmapGraph replace(
      UUID userId,
      @Nullable Long expectedVersion,
      @Nullable List<RoadmapEdgeRequest> requestedEdges,
      @Nullable List<RoadmapNodePositionRequest> requestedNodes,
      UUID administratorId) {
    identityService.requireRoadmapManagementAccess(userId, administratorId);
    List<TrackReference> accessibleTracks = accessibleTracks(userId);
    Map<String, TrackReference> trackByKey =
        accessibleTracks.stream()
            .collect(
                Collectors.toMap(
                    TrackReference::key,
                    track -> track,
                    (left, right) -> left,
                    LinkedHashMap::new));
    List<RoadmapEdge> edges = validate(requestedEdges, trackByKey.keySet());
    List<RoadmapNodePosition> nodes =
        requestedNodes == null
            ? currentNodes(userId, accessibleTracks)
            : validateNodes(requestedNodes, trackByKey.keySet());

    if (expectedVersion == null || expectedVersion < 0) {
      throw InvalidRoadmapException.invalidRequest();
    }
    if (roadmapRepository.claimVersion(userId, expectedVersion) != 1) {
      throw new ConcurrentRoadmapUpdateException();
    }

    edgeRepository.deleteAllByUserId(userId);
    edgeRepository.saveAll(
        edges.stream()
            .map(
                edge ->
                    UserRoadmapEdgeEntity.create(
                        userId,
                        trackByKey.get(edge.fromTrackKey()).id(),
                        trackByKey.get(edge.toTrackKey()).id()))
            .toList());
    positionRepository.deleteAllByUserId(userId);
    positionRepository.saveAll(
        nodes.stream()
            .map(
                node ->
                    UserRoadmapNodePositionEntity.create(
                        userId, trackByKey.get(node.trackKey()).id(), node.x(), node.y()))
            .toList());
    identityService.recordRoadmapUpdated(administratorId, userId);
    return new RoadmapGraph(expectedVersion + 1, edges, nodes);
  }

  private List<TrackReference> accessibleTracks(UUID userId) {
    List<TrackReference> activeTracks = trackLookupService.listActive();
    RoadmapUserAccess access = identityService.requireActiveUserAccess(userId);
    if (access.administrator()) {
      return activeTracks.stream()
          .filter(track -> !access.revokedTrackIds().contains(track.id()))
          .toList();
    }
    return activeTracks.stream()
        .filter(track -> access.grantedTrackIds().contains(track.id()))
        .toList();
  }

  private static List<RoadmapEdge> validate(
      @Nullable List<RoadmapEdgeRequest> requestedEdges, Set<String> accessibleTrackKeys) {
    if (requestedEdges == null
        || requestedEdges.size() > accessibleTrackKeys.size() * accessibleTrackKeys.size()) {
      throw InvalidRoadmapException.invalidRequest();
    }

    Set<RoadmapEdge> uniqueEdges = new LinkedHashSet<>();
    for (RoadmapEdgeRequest requestedEdge : requestedEdges) {
      if (requestedEdge == null
          || !validTrackKey(requestedEdge.fromTrackKey())
          || !validTrackKey(requestedEdge.toTrackKey())) {
        throw InvalidRoadmapException.invalidRequest();
      }
      String fromTrackKey = requestedEdge.fromTrackKey();
      String toTrackKey = requestedEdge.toTrackKey();
      if (!accessibleTrackKeys.contains(fromTrackKey)
          || !accessibleTrackKeys.contains(toTrackKey)) {
        throw InvalidRoadmapException.inaccessibleTrack();
      }
      RoadmapEdge edge = new RoadmapEdge(fromTrackKey, toTrackKey);
      if (fromTrackKey.equals(toTrackKey) || !uniqueEdges.add(edge)) {
        throw InvalidRoadmapException.invalidRequest();
      }
    }

    List<RoadmapEdge> edges = new ArrayList<>(uniqueEdges);
    rejectCycles(edges, accessibleTrackKeys);
    rejectInvalidEndpoints(edges, accessibleTrackKeys);
    return List.copyOf(edges);
  }

  private static List<RoadmapNodePosition> validateNodes(
      @Nullable List<RoadmapNodePositionRequest> requestedNodes, Set<String> accessibleTrackKeys) {
    if (requestedNodes == null || requestedNodes.size() != accessibleTrackKeys.size()) {
      throw InvalidRoadmapException.invalidRequest();
    }
    Map<String, RoadmapNodePosition> uniqueNodes = new LinkedHashMap<>();
    for (RoadmapNodePositionRequest requestedNode : requestedNodes) {
      if (requestedNode == null
          || !validTrackKey(requestedNode.trackKey())
          || !accessibleTrackKeys.contains(requestedNode.trackKey())
          || requestedNode.x() < 0
          || requestedNode.x() > 5000
          || requestedNode.y() < 0
          || requestedNode.y() > 5000
          || uniqueNodes.putIfAbsent(
                  requestedNode.trackKey(),
                  new RoadmapNodePosition(
                      requestedNode.trackKey(), requestedNode.x(), requestedNode.y()))
              != null) {
        throw InvalidRoadmapException.invalidRequest();
      }
    }
    return List.copyOf(uniqueNodes.values());
  }

  private List<RoadmapNodePosition> currentNodes(
      UUID userId, List<TrackReference> accessibleTracks) {
    Map<UUID, UserRoadmapNodePositionEntity> stored =
        positionRepository.findAllByUserId(userId).stream()
            .collect(Collectors.toMap(UserRoadmapNodePositionEntity::trackId, node -> node));
    List<RoadmapNodePosition> nodes = new ArrayList<>();
    for (int index = 0; index < accessibleTracks.size(); index++) {
      TrackReference track = accessibleTracks.get(index);
      UserRoadmapNodePositionEntity position = stored.get(track.id());
      if (position == null) {
        int[] fallback = defaultPosition(track.key(), index);
        nodes.add(new RoadmapNodePosition(track.key(), fallback[0], fallback[1]));
      } else {
        nodes.add(new RoadmapNodePosition(track.key(), position.x(), position.y()));
      }
    }
    return List.copyOf(nodes);
  }

  private static boolean validTrackKey(@Nullable String trackKey) {
    return trackKey != null && trackKey.length() <= 100 && TRACK_KEY.matcher(trackKey).matches();
  }

  private static void rejectCycles(List<RoadmapEdge> edges, Set<String> trackKeys) {
    Map<String, Integer> incomingCount = new HashMap<>();
    Map<String, List<String>> successors = new HashMap<>();
    for (String trackKey : trackKeys) {
      incomingCount.put(trackKey, 0);
      successors.put(trackKey, new ArrayList<>());
    }
    for (RoadmapEdge edge : edges) {
      successors.get(edge.fromTrackKey()).add(edge.toTrackKey());
      incomingCount.compute(edge.toTrackKey(), (key, count) -> count == null ? 1 : count + 1);
    }

    ArrayDeque<String> roots = new ArrayDeque<>();
    incomingCount.forEach(
        (trackKey, count) -> {
          if (count == 0) {
            roots.add(trackKey);
          }
        });
    int visited = 0;
    while (!roots.isEmpty()) {
      String trackKey = roots.remove();
      visited++;
      for (String successor : successors.get(trackKey)) {
        int remaining = incomingCount.computeIfPresent(successor, (key, count) -> count - 1);
        if (remaining == 0) {
          roots.add(successor);
        }
      }
    }
    if (visited != trackKeys.size()) {
      throw InvalidRoadmapException.cycle();
    }
  }

  private static void rejectInvalidEndpoints(List<RoadmapEdge> edges, Set<String> trackKeys) {
    if (trackKeys.size() <= 1) {
      return;
    }
    Set<String> hasIncoming =
        edges.stream().map(RoadmapEdge::toTrackKey).collect(Collectors.toSet());
    Set<String> hasOutgoing =
        edges.stream().map(RoadmapEdge::fromTrackKey).collect(Collectors.toSet());
    long starts = trackKeys.stream().filter(track -> !hasIncoming.contains(track)).count();
    long ends = trackKeys.stream().filter(track -> !hasOutgoing.contains(track)).count();
    if (starts != 1 || ends != 1) {
      throw InvalidRoadmapException.endpoints();
    }
  }

  private static int[] defaultPosition(String trackKey, int position) {
    return switch (trackKey) {
      case "algorithms" -> new int[] {40, 300};
      case "system-design" -> new int[] {320, 300};
      case "behavioral" -> new int[] {600, 100};
      case "cv" -> new int[] {600, 500};
      case "job-search" -> new int[] {850, 300};
      default -> new int[] {40 + position * 220, 300};
    };
  }
}
