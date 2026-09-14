package com.interviewroadmap.roadmap.service;

import com.interviewroadmap.catalog.model.entity.TrackReference;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.model.RoadmapUserAccess;
import com.interviewroadmap.identity.service.RoadmapIdentityService;
import com.interviewroadmap.roadmap.model.RoadmapEdge;
import com.interviewroadmap.roadmap.model.RoadmapGraph;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEntity;
import com.interviewroadmap.roadmap.model.request.RoadmapEdgeRequest;
import com.interviewroadmap.roadmap.repository.UserRoadmapEdgeRepository;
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
  private final UserRoadmapRepository roadmapRepository;

  public UserRoadmapService(
      RoadmapIdentityService identityService,
      TrackLookupService trackLookupService,
      UserRoadmapEdgeRepository edgeRepository,
      UserRoadmapRepository roadmapRepository) {
    this.identityService = identityService;
    this.trackLookupService = trackLookupService;
    this.edgeRepository = edgeRepository;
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
    return new RoadmapGraph(version, edges);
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
  }

  @Transactional
  public RoadmapGraph replace(
      UUID userId,
      @Nullable Long expectedVersion,
      @Nullable List<RoadmapEdgeRequest> requestedEdges,
      UUID administratorId) {
    identityService.requireActiveAdministrator(administratorId);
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
    identityService.recordRoadmapUpdated(administratorId, userId);
    return new RoadmapGraph(expectedVersion + 1, edges);
  }

  private List<TrackReference> accessibleTracks(UUID userId) {
    List<TrackReference> activeTracks = trackLookupService.listActive();
    RoadmapUserAccess access = identityService.requireActiveUserAccess(userId);
    if (access.administrator()) {
      return activeTracks;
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
    return List.copyOf(edges);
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
}
