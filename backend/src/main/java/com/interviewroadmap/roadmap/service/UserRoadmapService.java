package com.interviewroadmap.roadmap.service;

import com.interviewroadmap.catalog.model.entity.TrackReference;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.model.RoadmapUserAccess;
import com.interviewroadmap.identity.service.RoadmapIdentityService;
import com.interviewroadmap.roadmap.model.RoadmapEdge;
import com.interviewroadmap.roadmap.model.RoadmapGraph;
import com.interviewroadmap.roadmap.model.RoadmapNodePosition;
import com.interviewroadmap.roadmap.model.entity.RoadmapTerminal;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapNodePositionEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapTerminalEdgeEntity;
import com.interviewroadmap.roadmap.model.request.RoadmapEdgeRequest;
import com.interviewroadmap.roadmap.model.request.RoadmapNodePositionRequest;
import com.interviewroadmap.roadmap.repository.UserRoadmapEdgeRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapNodePositionRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapTerminalEdgeRepository;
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
  private final UserRoadmapTerminalEdgeRepository terminalEdgeRepository;
  private final UserRoadmapRepository roadmapRepository;

  public UserRoadmapService(
      RoadmapIdentityService identityService,
      TrackLookupService trackLookupService,
      UserRoadmapEdgeRepository edgeRepository,
      UserRoadmapNodePositionRepository positionRepository,
      UserRoadmapTerminalEdgeRepository terminalEdgeRepository,
      UserRoadmapRepository roadmapRepository) {
    this.identityService = identityService;
    this.trackLookupService = trackLookupService;
    this.edgeRepository = edgeRepository;
    this.positionRepository = positionRepository;
    this.terminalEdgeRepository = terminalEdgeRepository;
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
    RoadmapTerminals terminals = resolveTerminals(userId, edges, accessibleTracks, trackById);
    return new RoadmapGraph(
        version, edges, nodes, terminals.startTrackKeys(), terminals.endTrackKeys());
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
    TrackReference defaultStart = trackByKey.get("algorithms");
    TrackReference defaultEnd = trackByKey.get("job-search");
    if (defaultStart != null) {
      terminalEdgeRepository.saveAll(
          List.of(
              UserRoadmapTerminalEdgeEntity.create(
                  userId, RoadmapTerminal.START, defaultStart.id())));
    }
    if (defaultEnd != null) {
      terminalEdgeRepository.saveAll(
          List.of(
              UserRoadmapTerminalEdgeEntity.create(userId, RoadmapTerminal.END, defaultEnd.id())));
    }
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
      @Nullable List<String> requestedStartTrackKeys,
      @Nullable List<String> requestedEndTrackKeys,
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
    ValidatedRoadmap validated =
        validate(
            requestedEdges, requestedStartTrackKeys, requestedEndTrackKeys, trackByKey.keySet());
    List<RoadmapEdge> edges = validated.edges();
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
    terminalEdgeRepository.deleteAllByUserId(userId);
    terminalEdgeRepository.saveAll(
        terminalEntities(userId, RoadmapTerminal.START, validated.startTrackKeys(), trackByKey));
    terminalEdgeRepository.saveAll(
        terminalEntities(userId, RoadmapTerminal.END, validated.endTrackKeys(), trackByKey));
    identityService.recordRoadmapUpdated(administratorId, userId);
    return new RoadmapGraph(
        expectedVersion + 1, edges, nodes, validated.startTrackKeys(), validated.endTrackKeys());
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

  private static ValidatedRoadmap validate(
      @Nullable List<RoadmapEdgeRequest> requestedEdges,
      @Nullable List<String> requestedStartTrackKeys,
      @Nullable List<String> requestedEndTrackKeys,
      Set<String> accessibleTrackKeys) {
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
    List<String> startTrackKeys =
        validateTerminalKeys(
            requestedStartTrackKeys,
            inferredStarts(edges, accessibleTrackKeys),
            accessibleTrackKeys);
    List<String> endTrackKeys =
        validateTerminalKeys(
            requestedEndTrackKeys, inferredEnds(edges, accessibleTrackKeys), accessibleTrackKeys);
    rejectTerminalDirection(edges, startTrackKeys, endTrackKeys);
    rejectDisconnectedTracks(edges, accessibleTrackKeys, startTrackKeys, endTrackKeys);
    return new ValidatedRoadmap(List.copyOf(edges), startTrackKeys, endTrackKeys);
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

  private RoadmapTerminals resolveTerminals(
      UUID userId,
      List<RoadmapEdge> edges,
      List<TrackReference> accessibleTracks,
      Map<UUID, TrackReference> trackById) {
    Map<String, Integer> trackPosition = new HashMap<>();
    for (int index = 0; index < accessibleTracks.size(); index++) {
      trackPosition.put(accessibleTracks.get(index).key(), index);
    }
    List<UserRoadmapTerminalEdgeEntity> stored = terminalEdgeRepository.findAllByUserId(userId);
    List<String> starts =
        stored.stream()
            .filter(edge -> edge.terminal() == RoadmapTerminal.START)
            .map(UserRoadmapTerminalEdgeEntity::trackId)
            .filter(trackById::containsKey)
            .map(trackId -> trackById.get(trackId).key())
            .distinct()
            .sorted(Comparator.comparingInt(trackPosition::get))
            .toList();
    List<String> ends =
        stored.stream()
            .filter(edge -> edge.terminal() == RoadmapTerminal.END)
            .map(UserRoadmapTerminalEdgeEntity::trackId)
            .filter(trackById::containsKey)
            .map(trackId -> trackById.get(trackId).key())
            .distinct()
            .sorted(Comparator.comparingInt(trackPosition::get))
            .toList();
    Set<String> trackKeys =
        accessibleTracks.stream()
            .map(TrackReference::key)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    if (!coversAllTracks(edges, trackKeys, starts, ends)) {
      return new RoadmapTerminals(inferredStarts(edges, trackKeys), inferredEnds(edges, trackKeys));
    }
    return new RoadmapTerminals(starts, ends);
  }

  private static List<UserRoadmapTerminalEdgeEntity> terminalEntities(
      UUID userId,
      RoadmapTerminal terminal,
      List<String> trackKeys,
      Map<String, TrackReference> trackByKey) {
    return trackKeys.stream()
        .map(
            trackKey ->
                UserRoadmapTerminalEdgeEntity.create(
                    userId, terminal, trackByKey.get(trackKey).id()))
        .toList();
  }

  private static List<String> validateTerminalKeys(
      @Nullable List<String> requestedKeys,
      List<String> inferredKeys,
      Set<String> accessibleTrackKeys) {
    if (requestedKeys == null) {
      return inferredKeys;
    }
    if (requestedKeys.isEmpty()) {
      if (accessibleTrackKeys.isEmpty()) {
        return List.of();
      }
      throw InvalidRoadmapException.endpoints();
    }
    if (requestedKeys.size() > accessibleTrackKeys.size()) {
      throw InvalidRoadmapException.endpoints();
    }
    LinkedHashSet<String> unique = new LinkedHashSet<>();
    for (String trackKey : requestedKeys) {
      if (!validTrackKey(trackKey) || !accessibleTrackKeys.contains(trackKey)) {
        throw InvalidRoadmapException.inaccessibleTrack();
      }
      if (!unique.add(trackKey)) {
        throw InvalidRoadmapException.invalidRequest();
      }
    }
    return List.copyOf(unique);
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

  private static List<String> inferredStarts(List<RoadmapEdge> edges, Set<String> trackKeys) {
    Set<String> hasIncoming =
        edges.stream().map(RoadmapEdge::toTrackKey).collect(Collectors.toSet());
    return trackKeys.stream().filter(track -> !hasIncoming.contains(track)).toList();
  }

  private static List<String> inferredEnds(List<RoadmapEdge> edges, Set<String> trackKeys) {
    Set<String> hasOutgoing =
        edges.stream().map(RoadmapEdge::fromTrackKey).collect(Collectors.toSet());
    return trackKeys.stream().filter(track -> !hasOutgoing.contains(track)).toList();
  }

  private static void rejectDisconnectedTracks(
      List<RoadmapEdge> edges,
      Set<String> trackKeys,
      List<String> startTrackKeys,
      List<String> endTrackKeys) {
    if (!coversAllTracks(edges, trackKeys, startTrackKeys, endTrackKeys)) {
      throw InvalidRoadmapException.endpoints();
    }
  }

  private static void rejectTerminalDirection(
      List<RoadmapEdge> edges, List<String> startTrackKeys, List<String> endTrackKeys) {
    Set<String> tracksWithIncoming =
        edges.stream().map(RoadmapEdge::toTrackKey).collect(Collectors.toSet());
    Set<String> tracksWithOutgoing =
        edges.stream().map(RoadmapEdge::fromTrackKey).collect(Collectors.toSet());
    if (startTrackKeys.stream().anyMatch(tracksWithIncoming::contains)
        || endTrackKeys.stream().anyMatch(tracksWithOutgoing::contains)) {
      throw InvalidRoadmapException.endpoints();
    }
  }

  private static boolean coversAllTracks(
      List<RoadmapEdge> edges,
      Set<String> trackKeys,
      List<String> startTrackKeys,
      List<String> endTrackKeys) {
    if (trackKeys.isEmpty()) {
      return startTrackKeys.isEmpty() && endTrackKeys.isEmpty();
    }
    if (startTrackKeys.isEmpty() || endTrackKeys.isEmpty()) {
      return false;
    }
    return reachableTracks(edges, startTrackKeys, false).containsAll(trackKeys)
        && reachableTracks(edges, endTrackKeys, true).containsAll(trackKeys);
  }

  private static Set<String> reachableTracks(
      List<RoadmapEdge> edges, List<String> roots, boolean reverse) {
    Map<String, List<String>> adjacency = new HashMap<>();
    for (RoadmapEdge edge : edges) {
      String from = reverse ? edge.toTrackKey() : edge.fromTrackKey();
      String to = reverse ? edge.fromTrackKey() : edge.toTrackKey();
      adjacency.computeIfAbsent(from, ignored -> new ArrayList<>()).add(to);
    }
    Set<String> reached = new LinkedHashSet<>();
    ArrayDeque<String> pending = new ArrayDeque<>(roots);
    while (!pending.isEmpty()) {
      String current = pending.remove();
      if (reached.add(current)) {
        pending.addAll(adjacency.getOrDefault(current, List.of()));
      }
    }
    return reached;
  }

  private record RoadmapTerminals(List<String> startTrackKeys, List<String> endTrackKeys) {}

  private record ValidatedRoadmap(
      List<RoadmapEdge> edges, List<String> startTrackKeys, List<String> endTrackKeys) {}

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
