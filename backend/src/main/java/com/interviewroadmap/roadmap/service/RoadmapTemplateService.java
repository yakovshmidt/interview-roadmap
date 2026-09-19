package com.interviewroadmap.roadmap.service;

import com.interviewroadmap.catalog.model.entity.TrackReference;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.model.entity.TrackGrantOption;
import com.interviewroadmap.identity.service.RoadmapIdentityService;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.roadmap.model.RoadmapEdge;
import com.interviewroadmap.roadmap.model.RoadmapGraph;
import com.interviewroadmap.roadmap.model.RoadmapNodePosition;
import com.interviewroadmap.roadmap.model.RoadmapTemplate;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateTerminalEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateTrackEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTerminal;
import com.interviewroadmap.roadmap.model.request.RoadmapEdgeRequest;
import com.interviewroadmap.roadmap.model.request.RoadmapNodePositionRequest;
import com.interviewroadmap.roadmap.model.request.SaveRoadmapTemplateRequest;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateEdgeRepository;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateRepository;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateTerminalEdgeRepository;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateTrackRepository;
import java.time.Clock;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

public class RoadmapTemplateService {

  private static final int MAX_NAME_LENGTH = 120;
  private static final int MAX_DESCRIPTION_LENGTH = 500;

  private final RoadmapIdentityService identityService;
  private final TrackGrantService trackGrantService;
  private final TrackLookupService trackLookupService;
  private final UserRoadmapService userRoadmapService;
  private final RoadmapTemplateRepository templateRepository;
  private final RoadmapTemplateTrackRepository trackRepository;
  private final RoadmapTemplateEdgeRepository edgeRepository;
  private final RoadmapTemplateTerminalEdgeRepository terminalRepository;
  private final Clock clock;

  public RoadmapTemplateService(
      RoadmapIdentityService identityService,
      TrackGrantService trackGrantService,
      TrackLookupService trackLookupService,
      UserRoadmapService userRoadmapService,
      RoadmapTemplateRepository templateRepository,
      RoadmapTemplateTrackRepository trackRepository,
      RoadmapTemplateEdgeRepository edgeRepository,
      RoadmapTemplateTerminalEdgeRepository terminalRepository,
      Clock clock) {
    this.identityService = identityService;
    this.trackGrantService = trackGrantService;
    this.trackLookupService = trackLookupService;
    this.userRoadmapService = userRoadmapService;
    this.templateRepository = templateRepository;
    this.trackRepository = trackRepository;
    this.edgeRepository = edgeRepository;
    this.terminalRepository = terminalRepository;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<RoadmapTemplate> list(UUID administratorId) {
    identityService.requireActiveAdministrator(administratorId);
    return templateRepository.findAllByOrderByNameAsc().stream().map(this::load).toList();
  }

  @Transactional(readOnly = true)
  public RoadmapTemplate get(UUID templateId, UUID administratorId) {
    identityService.requireActiveAdministrator(administratorId);
    return load(requireTemplate(templateId));
  }

  @Transactional
  public RoadmapTemplate create(
      @Nullable SaveRoadmapTemplateRequest request, UUID administratorId) {
    identityService.requireActiveAdministrator(administratorId);
    TemplateDraft draft = validateRequest(request, false);
    if (templateRepository.existsByName(draft.name())) {
      throw new InvalidRoadmapTemplateException();
    }
    UUID templateId = UUID.randomUUID();
    RoadmapTemplateEntity template =
        RoadmapTemplateEntity.create(
            templateId, draft.name(), draft.description(), clock.instant());
    try {
      templateRepository.saveAndFlush(template);
    } catch (DataIntegrityViolationException exception) {
      throw new InvalidRoadmapTemplateException();
    }
    replaceChildren(templateId, draft);
    RoadmapTemplate created = load(template);
    identityService.recordRoadmapTemplateCreated(administratorId, templateId, created.version());
    return created;
  }

  @Transactional
  public RoadmapTemplate update(
      UUID templateId, @Nullable SaveRoadmapTemplateRequest request, UUID administratorId) {
    identityService.requireActiveAdministrator(administratorId);
    TemplateDraft draft = validateRequest(request, true);
    RoadmapTemplateEntity existing = requireTemplate(templateId);
    if (request == null || request.expectedVersion() == null || request.expectedVersion() < 0) {
      throw new InvalidRoadmapTemplateException();
    }
    if (!existing.name().equals(draft.name()) && templateRepository.existsByName(draft.name())) {
      throw new InvalidRoadmapTemplateException();
    }
    try {
      if (templateRepository.updateMetadata(
              templateId, request.expectedVersion(), draft.name(), draft.description())
          != 1) {
        throw new ConcurrentRoadmapTemplateUpdateException();
      }
    } catch (DataIntegrityViolationException exception) {
      throw new InvalidRoadmapTemplateException();
    }
    replaceChildren(templateId, draft);
    RoadmapTemplate updated = load(requireTemplate(templateId));
    identityService.recordRoadmapTemplateUpdated(administratorId, templateId, updated.version());
    return updated;
  }

  @Transactional
  public void delete(UUID templateId, long expectedVersion, UUID administratorId) {
    identityService.requireActiveAdministrator(administratorId);
    if (expectedVersion < 0) {
      throw new ConcurrentRoadmapTemplateUpdateException();
    }
    if (templateRepository.deleteByIdAndVersion(templateId, expectedVersion) != 1) {
      if (templateRepository.findById(templateId).isEmpty()) {
        throw new RoadmapTemplateNotFoundException(templateId);
      }
      throw new ConcurrentRoadmapTemplateUpdateException();
    }
    identityService.recordRoadmapTemplateDeleted(administratorId, templateId, expectedVersion);
  }

  @Transactional
  public RoadmapGraph apply(
      UUID userId,
      @Nullable UUID templateId,
      @Nullable Long expectedTemplateVersion,
      @Nullable Long expectedRoadmapVersion,
      UUID administratorId) {
    if (templateId == null
        || expectedTemplateVersion == null
        || expectedTemplateVersion < 0
        || expectedRoadmapVersion == null
        || expectedRoadmapVersion < 0) {
      throw new InvalidRoadmapTemplateException();
    }
    identityService.requireRoadmapManagementAccess(userId, administratorId);
    RoadmapTemplateEntity lockedTemplate = requireTemplateForUpdate(templateId);
    if (lockedTemplate.version() != expectedTemplateVersion) {
      throw new ConcurrentRoadmapTemplateUpdateException();
    }
    RoadmapTemplate template = load(lockedTemplate);
    validateLoadedTemplate(template);
    Set<String> templateTracks = Set.copyOf(template.trackKeys());
    for (TrackGrantOption option : trackGrantService.listOptions(userId, administratorId)) {
      if (templateTracks.contains(option.trackKey()) && !option.granted()) {
        trackGrantService.grant(userId, option.trackKey(), administratorId);
      } else if (!templateTracks.contains(option.trackKey()) && option.granted()) {
        trackGrantService.revoke(userId, option.trackKey(), administratorId);
      }
    }
    RoadmapGraph roadmap =
        userRoadmapService.replace(
            userId,
            expectedRoadmapVersion,
            template.edges().stream()
                .map(edge -> new RoadmapEdgeRequest(edge.fromTrackKey(), edge.toTrackKey()))
                .toList(),
            template.nodes().stream()
                .map(node -> new RoadmapNodePositionRequest(node.trackKey(), node.x(), node.y()))
                .toList(),
            template.startTrackKeys(),
            template.endTrackKeys(),
            administratorId);
    identityService.recordRoadmapTemplateApplied(
        administratorId, userId, template.id(), template.version());
    return roadmap;
  }

  private TemplateDraft validateRequest(
      @Nullable SaveRoadmapTemplateRequest request, boolean update) {
    if (request == null
        || request.name() == null
        || request.description() == null
        || request.trackKeys() == null
        || request.edges() == null
        || request.nodes() == null
        || request.startTrackKeys() == null
        || request.endTrackKeys() == null
        || (!update && request.expectedVersion() != null)) {
      throw new InvalidRoadmapTemplateException();
    }
    String name = request.name().strip();
    String description = request.description().strip();
    if (name.isEmpty()
        || name.length() > MAX_NAME_LENGTH
        || description.length() > MAX_DESCRIPTION_LENGTH) {
      throw new InvalidRoadmapTemplateException();
    }
    LinkedHashSet<String> trackKeys = new LinkedHashSet<>(request.trackKeys());
    if (trackKeys.size() != request.trackKeys().size() || trackKeys.isEmpty()) {
      throw new InvalidRoadmapTemplateException();
    }
    Set<String> activeTrackKeys =
        trackLookupService.listActive().stream()
            .map(TrackReference::key)
            .collect(Collectors.toSet());
    if (!activeTrackKeys.containsAll(trackKeys)) {
      throw InvalidRoadmapException.inaccessibleTrack();
    }
    UserRoadmapService.ValidatedRoadmap graph =
        UserRoadmapService.validate(
            request.edges(), request.startTrackKeys(), request.endTrackKeys(), trackKeys);
    List<RoadmapNodePosition> nodes = UserRoadmapService.validateNodes(request.nodes(), trackKeys);
    return new TemplateDraft(
        name,
        description,
        List.copyOf(trackKeys),
        graph.edges(),
        nodes,
        graph.startTrackKeys(),
        graph.endTrackKeys());
  }

  private void replaceChildren(UUID templateId, TemplateDraft draft) {
    Map<String, TrackReference> trackByKey =
        trackLookupService.listActive().stream()
            .collect(Collectors.toMap(TrackReference::key, Function.identity()));
    terminalRepository.deleteAllByTemplateId(templateId);
    edgeRepository.deleteAllByTemplateId(templateId);
    trackRepository.deleteAllByTemplateId(templateId);
    trackRepository.saveAll(
        draft.nodes().stream()
            .map(
                node ->
                    RoadmapTemplateTrackEntity.create(
                        templateId, trackByKey.get(node.trackKey()).id(), node.x(), node.y()))
            .toList());
    edgeRepository.saveAll(
        draft.edges().stream()
            .map(
                edge ->
                    RoadmapTemplateEdgeEntity.create(
                        templateId,
                        trackByKey.get(edge.fromTrackKey()).id(),
                        trackByKey.get(edge.toTrackKey()).id()))
            .toList());
    terminalRepository.saveAll(
        draft.startTrackKeys().stream()
            .map(
                trackKey ->
                    RoadmapTemplateTerminalEdgeEntity.create(
                        templateId, RoadmapTerminal.START, trackByKey.get(trackKey).id()))
            .toList());
    terminalRepository.saveAll(
        draft.endTrackKeys().stream()
            .map(
                trackKey ->
                    RoadmapTemplateTerminalEdgeEntity.create(
                        templateId, RoadmapTerminal.END, trackByKey.get(trackKey).id()))
            .toList());
  }

  private RoadmapTemplateEntity requireTemplate(UUID templateId) {
    return templateRepository
        .findById(templateId)
        .orElseThrow(() -> new RoadmapTemplateNotFoundException(templateId));
  }

  private RoadmapTemplateEntity requireTemplateForUpdate(UUID templateId) {
    return templateRepository
        .findByIdForUpdate(templateId)
        .orElseThrow(() -> new RoadmapTemplateNotFoundException(templateId));
  }

  private static void validateLoadedTemplate(RoadmapTemplate template) {
    Set<String> trackKeys = Set.copyOf(template.trackKeys());
    try {
      UserRoadmapService.validate(
          template.edges().stream()
              .map(edge -> new RoadmapEdgeRequest(edge.fromTrackKey(), edge.toTrackKey()))
              .toList(),
          template.startTrackKeys(),
          template.endTrackKeys(),
          trackKeys);
      UserRoadmapService.validateNodes(
          template.nodes().stream()
              .map(node -> new RoadmapNodePositionRequest(node.trackKey(), node.x(), node.y()))
              .toList(),
          trackKeys);
    } catch (InvalidRoadmapException exception) {
      throw new InvalidRoadmapTemplateException();
    }
  }

  private RoadmapTemplate load(RoadmapTemplateEntity template) {
    Map<UUID, TrackReference> trackById =
        trackLookupService.listActive().stream()
            .collect(Collectors.toMap(TrackReference::id, Function.identity()));
    List<RoadmapTemplateTrackEntity> storedTracks =
        trackRepository.findAllByTemplateId(template.id()).stream()
            .filter(node -> trackById.containsKey(node.trackId()))
            .sorted(Comparator.comparing(node -> trackById.get(node.trackId()).key()))
            .toList();
    List<String> trackKeys =
        storedTracks.stream().map(node -> trackById.get(node.trackId()).key()).toList();
    Map<String, Integer> order = new LinkedHashMap<>();
    for (int index = 0; index < trackKeys.size(); index++) {
      order.put(trackKeys.get(index), index);
    }
    List<RoadmapEdge> edges =
        edgeRepository.findAllByTemplateId(template.id()).stream()
            .filter(
                edge ->
                    trackById.containsKey(edge.predecessorTrackId())
                        && trackById.containsKey(edge.successorTrackId()))
            .map(
                edge ->
                    new RoadmapEdge(
                        trackById.get(edge.predecessorTrackId()).key(),
                        trackById.get(edge.successorTrackId()).key()))
            .sorted(
                Comparator.comparingInt((RoadmapEdge edge) -> order.get(edge.fromTrackKey()))
                    .thenComparingInt(edge -> order.get(edge.toTrackKey())))
            .toList();
    List<RoadmapNodePosition> nodes =
        storedTracks.stream()
            .map(
                node ->
                    new RoadmapNodePosition(
                        trackById.get(node.trackId()).key(), node.x(), node.y()))
            .toList();
    List<RoadmapTemplateTerminalEdgeEntity> terminals =
        terminalRepository.findAllByTemplateId(template.id());
    List<String> starts = terminalKeys(terminals, RoadmapTerminal.START, trackById, order);
    List<String> ends = terminalKeys(terminals, RoadmapTerminal.END, trackById, order);
    return new RoadmapTemplate(
        template.id(),
        template.name(),
        template.description(),
        template.version(),
        trackKeys,
        edges,
        nodes,
        starts,
        ends);
  }

  private static List<String> terminalKeys(
      List<RoadmapTemplateTerminalEdgeEntity> terminals,
      RoadmapTerminal terminal,
      Map<UUID, TrackReference> trackById,
      Map<String, Integer> order) {
    return terminals.stream()
        .filter(edge -> edge.terminal() == terminal)
        .filter(edge -> trackById.containsKey(edge.trackId()))
        .map(edge -> trackById.get(edge.trackId()).key())
        .sorted(Comparator.comparingInt(order::get))
        .toList();
  }

  private record TemplateDraft(
      String name,
      String description,
      List<String> trackKeys,
      List<RoadmapEdge> edges,
      List<RoadmapNodePosition> nodes,
      List<String> startTrackKeys,
      List<String> endTrackKeys) {}
}
