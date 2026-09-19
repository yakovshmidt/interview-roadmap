import {
  useEffect,
  useId,
  useMemo,
  useRef,
  useState,
  type CSSProperties,
  type KeyboardEvent,
  type PointerEvent,
} from 'react';
import { useBlocker } from 'react-router';

import {
  canConnectRoadmapTracks,
  hasCompleteRoadmapPath,
  sameRoadmapEdges,
  sameRoadmapNodePositions,
  sortRoadmapEdges,
  type RoadmapEdge,
  type RoadmapNodePosition,
} from '../../roadmap/roadmap-graph';
import type { AdminUser, TrackGrantOption } from '../users/admin-users';
import {
  AdminRoadmapApiError,
  type AdminRoadmapProblemCode,
  useAdminRoadmap,
  useReplaceAdminRoadmap,
} from './admin-roadmap';
import {
  createDefaultRoadmapPositions,
  roadmapCanvasDimensions,
  roadmapNodeHeight,
  roadmapNodeWidth,
} from './admin-roadmap-layout';
import {
  RoadmapTemplateApiError,
  type RoadmapTemplateSummary,
  useApplyRoadmapTemplate,
  useDeleteRoadmapTemplate,
  useRoadmapTemplates,
  useSaveRoadmapTemplate,
} from './roadmap-templates';

/* eslint-disable react-a11y/prefer-tag-over-role -- SVG arrow paths follow the connection geometry and implement keyboard button semantics. */

type EditorTrack = { readonly key: string; readonly title: string };
type DragState = {
  readonly trackKey: string;
  readonly pointerId: number;
  readonly offsetX: number;
  readonly offsetY: number;
};
type RoadmapDraft = {
  readonly edges: readonly RoadmapEdge[];
  readonly nodes: readonly RoadmapNodePosition[];
  readonly startTrackKeys: readonly string[];
  readonly endTrackKeys: readonly string[];
};

const nodeWidth = roadmapNodeWidth;
const nodeHeight = roadmapNodeHeight;
const terminalSize = 74;
const startNodeKey = '__start__';
const endNodeKey = '__end__';
const minimumZoom = 0.25;
const maximumZoom = 1.5;
const zoomStep = 0.25;
const historyLimit = 50;
const maximumNodeCoordinate = 5000;

type VisualConnection =
  | { readonly kind: 'track'; readonly from: string; readonly to: string }
  | { readonly kind: 'start'; readonly from: typeof startNodeKey; readonly to: string }
  | { readonly kind: 'end'; readonly from: string; readonly to: typeof endNodeKey };

export function AdminRoadmapCanvasEditor({
  user,
  grantedTracks,
  editorId,
  onDirtyChange,
  onPendingChange,
  onRecoveryFocus,
}: {
  readonly user: AdminUser;
  readonly grantedTracks: readonly TrackGrantOption[];
  readonly editorId: string;
  readonly onDirtyChange: (dirty: boolean) => void;
  readonly onPendingChange: (pending: boolean) => void;
  readonly onRecoveryFocus: (code: AdminRoadmapProblemCode | null) => void;
}) {
  const tracks = useMemo<readonly EditorTrack[]>(
    () => grantedTracks.map(({ trackKey, title }) => ({ key: trackKey, title })),
    [grantedTracks],
  );
  const trackKeys = useMemo(() => new Set(tracks.map(({ key }) => key)), [tracks]);
  const trackByKey = useMemo(() => new Map(tracks.map((track) => [track.key, track])), [tracks]);
  const roadmapQuery = useAdminRoadmap(user.userId);
  const mutation = useReplaceAdminRoadmap(user.userId);
  const templatesQuery = useRoadmapTemplates();
  const templateMutation = useApplyRoadmapTemplate(user.userId);
  const saveTemplateMutation = useSaveRoadmapTemplate();
  const deleteTemplateMutation = useDeleteRoadmapTemplate();
  const [selectedTemplateId, setSelectedTemplateId] = useState('');
  const [templateFormMode, setTemplateFormMode] = useState<'create' | 'edit' | null>(null);
  const [templateEditTarget, setTemplateEditTarget] = useState<RoadmapTemplateSummary | null>(null);
  const [templateName, setTemplateName] = useState('');
  const [templateDescription, setTemplateDescription] = useState('');
  const [draftEdgesOverride, setDraftEdgesOverride] = useState<readonly RoadmapEdge[] | null>(null);
  const [draftNodesOverride, setDraftNodesOverride] = useState<
    readonly RoadmapNodePosition[] | null
  >(null);
  const [draftStartOverride, setDraftStartOverride] = useState<readonly string[] | null>(null);
  const [draftEndOverride, setDraftEndOverride] = useState<readonly string[] | null>(null);
  const [connectingFrom, setConnectingFrom] = useState<string | null>(null);
  const [dragging, setDragging] = useState<DragState | null>(null);
  const [zoom, setZoom] = useState(1);
  const [pastDrafts, setPastDrafts] = useState<readonly RoadmapDraft[]>([]);
  const [futureDrafts, setFutureDrafts] = useState<readonly RoadmapDraft[]>([]);
  const [announcement, setAnnouncement] = useState('');
  const [editorError, setEditorError] = useState<string | null>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  const templateSelect = useRef<HTMLSelectElement>(null);
  const templateCreateToggle = useRef<HTMLButtonElement>(null);
  const canvas = useRef<HTMLDivElement>(null);
  const canvasViewport = useRef<HTMLElement>(null);
  const dragStartDraft = useRef<RoadmapDraft | null>(null);
  const markerId = `roadmap-arrow-${useId().replaceAll(':', '')}`;

  const serverEdges = useMemo(
    () =>
      (roadmapQuery.data?.edges ?? []).filter(
        (edge) => trackKeys.has(edge.fromTrackKey) && trackKeys.has(edge.toTrackKey),
      ),
    [roadmapQuery.data, trackKeys],
  );
  const fallbackNodes = useMemo(
    () => createDefaultRoadmapPositions(tracks, serverEdges),
    [tracks, serverEdges],
  );
  const serverNodes = useMemo(() => {
    const stored = new Map(
      (roadmapQuery.data?.nodes ?? [])
        .filter(({ trackKey }) => trackKeys.has(trackKey))
        .map((node) => [node.trackKey, node]),
    );
    return tracks.map(
      (track) =>
        stored.get(track.key) ??
        fallbackNodes.get(track.key) ?? { trackKey: track.key, x: 0, y: 0 },
    );
  }, [fallbackNodes, roadmapQuery.data, trackKeys, tracks]);
  const draftEdges = (draftEdgesOverride ?? serverEdges).filter(
    (edge) => trackKeys.has(edge.fromTrackKey) && trackKeys.has(edge.toTrackKey),
  );
  const draftNodes = (draftNodesOverride ?? serverNodes).filter(({ trackKey }) =>
    trackKeys.has(trackKey),
  );
  const inferredTerminals = inferTerminalKeys(tracks, serverEdges);
  const storedStartTrackKeys = (roadmapQuery.data?.startTrackKeys ?? []).filter((key) =>
    trackKeys.has(key),
  );
  const storedEndTrackKeys = (roadmapQuery.data?.endTrackKeys ?? []).filter((key) =>
    trackKeys.has(key),
  );
  const serverStartTrackKeys =
    storedStartTrackKeys.length === 0 ? inferredTerminals.startTrackKeys : storedStartTrackKeys;
  const serverEndTrackKeys =
    storedEndTrackKeys.length === 0 ? inferredTerminals.endTrackKeys : storedEndTrackKeys;
  const inferredDraftTerminals = inferTerminalKeys(tracks, draftEdges);
  const draftStartTrackKeys = (
    draftStartOverride ??
    (storedStartTrackKeys.length === 0
      ? inferredDraftTerminals.startTrackKeys
      : storedStartTrackKeys)
  ).filter((key) => trackKeys.has(key));
  const draftEndTrackKeys = (
    draftEndOverride ??
    (storedEndTrackKeys.length === 0 ? inferredDraftTerminals.endTrackKeys : storedEndTrackKeys)
  ).filter((key) => trackKeys.has(key));
  const positions = new Map(draftNodes.map((node) => [node.trackKey, node]));
  const { width: canvasWidth, height: canvasHeight } = roadmapCanvasDimensions(
    tracks,
    draftEdges,
    draftNodes,
  );
  const hasCompletePath = hasCompleteRoadmapPath(tracks, draftEdges, {
    startTrackKeys: draftStartTrackKeys,
    endTrackKeys: draftEndTrackKeys,
  });
  const autoLayoutNodes = [...createDefaultRoadmapPositions(tracks, draftEdges).values()];
  const visualConnections: readonly VisualConnection[] = [
    ...draftStartTrackKeys.map<VisualConnection>((to) => ({
      kind: 'start',
      from: startNodeKey,
      to,
    })),
    ...draftEdges.map(({ fromTrackKey, toTrackKey }) => ({
      kind: 'track' as const,
      from: fromTrackKey,
      to: toTrackKey,
    })),
    ...draftEndTrackKeys.map<VisualConnection>((from) => ({
      kind: 'end',
      from,
      to: endNodeKey,
    })),
  ];
  const hasChanges =
    !sameRoadmapEdges(draftEdges, serverEdges) ||
    !sameRoadmapNodePositions(draftNodes, serverNodes) ||
    !sameStringSet(draftStartTrackKeys, serverStartTrackKeys) ||
    !sameStringSet(draftEndTrackKeys, serverEndTrackKeys);
  const currentDraft: RoadmapDraft = {
    edges: draftEdges,
    nodes: draftNodes,
    startTrackKeys: draftStartTrackKeys,
    endTrackKeys: draftEndTrackKeys,
  };
  const selectedTemplate = templatesQuery.data?.find(({ id }) => id === selectedTemplateId);
  const mutationPending =
    mutation.isPending ||
    templateMutation.isPending ||
    saveTemplateMutation.isPending ||
    deleteTemplateMutation.isPending;
  const navigationBlocker = useBlocker(hasChanges || mutationPending);

  useEffect(() => {
    onDirtyChange(hasChanges);
  }, [hasChanges, onDirtyChange]);
  useEffect(() => {
    onPendingChange(mutationPending);
  }, [mutationPending, onPendingChange]);
  useEffect(() => {
    if (!hasChanges) return;
    const warnAboutUnsavedChanges = (event: BeforeUnloadEvent) => {
      event.preventDefault();
    };
    window.addEventListener('beforeunload', warnAboutUnsavedChanges);
    return () => {
      window.removeEventListener('beforeunload', warnAboutUnsavedChanges);
    };
  }, [hasChanges]);
  useEffect(() => {
    if (navigationBlocker.state !== 'blocked') return;
    if (mutationPending) {
      navigationBlocker.reset();
      return;
    }
    if (window.confirm('Leave this page and discard unsaved roadmap changes?')) {
      navigationBlocker.proceed();
    } else {
      navigationBlocker.reset();
    }
  }, [mutationPending, navigationBlocker]);

  const applyDraft = (draft: RoadmapDraft) => {
    setDraftEdgesOverride(draft.edges);
    setDraftNodesOverride(draft.nodes);
    setDraftStartOverride(draft.startTrackKeys);
    setDraftEndOverride(draft.endTrackKeys);
    setConnectingFrom(null);
    setDragging(null);
    dragStartDraft.current = null;
    setEditorError(null);
    mutation.reset();
  };
  const rememberDraft = (draft: RoadmapDraft) => {
    setPastDrafts((past) => [...past.slice(-(historyLimit - 1)), draft]);
    setFutureDrafts([]);
  };
  const rememberCurrentDraft = () => {
    rememberDraft(currentDraft);
  };
  const undo = () => {
    const previous = pastDrafts.at(-1);
    if (previous === undefined) return;
    setPastDrafts(pastDrafts.slice(0, -1));
    setFutureDrafts((future) => [currentDraft, ...future].slice(0, historyLimit));
    applyDraft(previous);
    setAnnouncement('Last roadmap change undone.');
  };
  const redo = () => {
    const next = futureDrafts[0];
    if (next === undefined) return;
    setFutureDrafts(futureDrafts.slice(1));
    setPastDrafts((past) => [...past.slice(-(historyLimit - 1)), currentDraft]);
    applyDraft(next);
    setAnnouncement('Roadmap change restored.');
  };

  const updateEdges = (edges: readonly RoadmapEdge[]) => {
    setDraftEdgesOverride(sortRoadmapEdges(edges, tracks));
    mutation.reset();
  };
  const updatePosition = (trackKey: string, x: number, y: number) => {
    setDraftNodesOverride(
      draftNodes.map((node) =>
        node.trackKey === trackKey ? { ...node, x: Math.round(x), y: Math.round(y) } : node,
      ),
    );
    mutation.reset();
  };

  const connect = (fromTrackKey: string, toTrackKey: string) => {
    if (fromTrackKey === startNodeKey) {
      const to = trackByKey.get(toTrackKey);
      if (
        to === undefined ||
        draftStartTrackKeys.includes(toTrackKey) ||
        draftEdges.some(({ toTrackKey: destination }) => destination === toTrackKey)
      )
        return;
      setDraftStartOverride([...draftStartTrackKeys, toTrackKey]);
      rememberCurrentDraft();
      setConnectingFrom(null);
      setEditorError(null);
      mutation.reset();
      setAnnouncement(`Start now leads to ${to.title}.`);
      return;
    }
    const from = trackByKey.get(fromTrackKey);
    const to = trackByKey.get(toTrackKey);
    if (from === undefined || to === undefined) return;
    if (!canConnectRoadmapTracks(draftEdges, fromTrackKey, toTrackKey)) {
      const message =
        fromTrackKey === toTrackKey
          ? 'A track cannot connect to itself.'
          : `Cannot connect ${from.title} to ${to.title}: that would duplicate a connection or create a cycle.`;
      setEditorError(message);
      setAnnouncement(message);
      return;
    }
    rememberCurrentDraft();
    updateEdges([...draftEdges, { fromTrackKey, toTrackKey }]);
    setConnectingFrom(null);
    setEditorError(null);
    setAnnouncement(`${from.title} now leads to ${to.title}.`);
  };

  const connectToEnd = (fromTrackKey: string) => {
    const from = trackByKey.get(fromTrackKey);
    if (
      from === undefined ||
      draftEndTrackKeys.includes(fromTrackKey) ||
      draftEdges.some(({ fromTrackKey: source }) => source === fromTrackKey)
    )
      return;
    rememberCurrentDraft();
    setDraftEndOverride([...draftEndTrackKeys, fromTrackKey]);
    setConnectingFrom(null);
    setEditorError(null);
    mutation.reset();
    setAnnouncement(`${from.title} now leads to End.`);
  };

  const remove = (connection: VisualConnection) => {
    rememberCurrentDraft();
    if (connection.kind === 'start') {
      setDraftStartOverride(draftStartTrackKeys.filter((key) => key !== connection.to));
    } else if (connection.kind === 'end') {
      setDraftEndOverride(draftEndTrackKeys.filter((key) => key !== connection.from));
    } else {
      updateEdges(
        draftEdges.filter(
          (candidate) =>
            candidate.fromTrackKey !== connection.from || candidate.toTrackKey !== connection.to,
        ),
      );
    }
    mutation.reset();
    setEditorError(null);
    setAnnouncement('Connection removed.');
  };

  const saveRoadmap = (restoreFocus = false) => {
    if (roadmapQuery.data === undefined || !hasCompletePath) return;
    mutation.mutate(
      {
        version: roadmapQuery.data.version,
        edges: sortRoadmapEdges(draftEdges, tracks),
        nodes: draftNodes,
        startTrackKeys: draftStartTrackKeys,
        endTrackKeys: draftEndTrackKeys,
      },
      {
        onError: (error) => {
          if (error instanceof AdminRoadmapApiError) {
            onRecoveryFocus(error.code);
            if (restoreFocus && !requiresExternalRecovery(error)) focusHeading(heading);
          } else if (restoreFocus) focusHeading(heading);
        },
        onSuccess: () => {
          setDraftEdgesOverride(null);
          setDraftNodesOverride(null);
          setDraftStartOverride(null);
          setDraftEndOverride(null);
          setPastDrafts([]);
          setFutureDrafts([]);
          setEditorError(null);
          setAnnouncement(`Roadmap saved for ${user.displayName}.`);
          if (restoreFocus) focusHeading(heading);
        },
      },
    );
  };

  const resetDraft = (copy: string) => {
    setDraftEdgesOverride(null);
    setDraftNodesOverride(null);
    setDraftStartOverride(null);
    setDraftEndOverride(null);
    setConnectingFrom(null);
    setDragging(null);
    dragStartDraft.current = null;
    setEditorError(null);
    setPastDrafts([]);
    setFutureDrafts([]);
    mutation.reset();
    setAnnouncement(copy);
  };

  const changeZoom = (delta: number) => {
    setZoom((current) =>
      clamp(Math.round((current + delta) * 100) / 100, minimumZoom, maximumZoom),
    );
  };

  const autoLayout = () => {
    if (sameRoadmapNodePositions(draftNodes, autoLayoutNodes)) return;
    rememberCurrentDraft();
    setDraftNodesOverride(autoLayoutNodes);
    setConnectingFrom(null);
    setDragging(null);
    dragStartDraft.current = null;
    setEditorError(null);
    mutation.reset();
    setAnnouncement('Tracks arranged automatically.');
  };

  const fitRoadmap = () => {
    const viewport = canvasViewport.current;
    if (viewport === null) return;
    const fittedZoom = clamp(
      Math.min(
        (viewport.clientWidth - 24) / canvasWidth,
        (viewport.clientHeight - 24) / canvasHeight,
      ),
      minimumZoom,
      maximumZoom,
    );
    setZoom(Math.round(fittedZoom * 100) / 100);
    viewport.scrollLeft = 0;
    viewport.scrollTop = 0;
    setAnnouncement('Roadmap fitted to the canvas viewport.');
  };

  const reloadLatest = async () => {
    const result = await roadmapQuery.refetch();
    if (!result.isSuccess) return;
    templateMutation.reset();
    resetDraft(`Latest roadmap loaded for ${user.displayName}.`);
    focusHeading(heading);
  };

  const retryLoad = async () => {
    const result = await roadmapQuery.refetch();
    if (!result.isSuccess) return;
    mutation.reset();
    focusHeading(heading);
  };

  const applySelectedTemplate = () => {
    if (
      selectedTemplateId === '' ||
      roadmapQuery.data === undefined ||
      hasChanges ||
      !window.confirm(
        `Apply this template to ${user.displayName}? It will replace track access and the current roadmap.`,
      )
    ) {
      return;
    }
    if (selectedTemplate === undefined) return;
    templateMutation.mutate(
      {
        userId: user.userId,
        templateId: selectedTemplateId,
        expectedTemplateVersion: selectedTemplate.version,
        expectedRoadmapVersion: roadmapQuery.data.version,
      },
      {
        onError: (error) => {
          if (!(error instanceof RoadmapTemplateApiError)) return;
          if (
            error.code === 'USER_NOT_ACTIVE' ||
            error.code === 'USER_NOT_FOUND' ||
            error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' ||
            error.code === 'TRACK_NOT_FOUND'
          ) {
            onRecoveryFocus(error.code);
          }
          if (
            error.code === 'ROADMAP_TEMPLATE_NOT_FOUND' ||
            error.code === 'ROADMAP_TEMPLATE_CONCURRENT_UPDATE'
          ) {
            setSelectedTemplateId('');
          }
        },
        onSuccess: () => {
          resetDraft(`${selectedTemplate.name} applied to ${user.displayName}.`);
          setSelectedTemplateId('');
        },
      },
    );
  };

  const saveCurrentPathAsTemplate = () => {
    const name = templateName.trim();
    const description = templateDescription.trim();
    if (name === '' || !hasCompletePath) return;
    const editing = templateFormMode === 'edit';
    const editTarget = editing ? templateEditTarget : null;
    if (editing && editTarget === null) return;
    if (
      editTarget !== null &&
      !window.confirm(`Replace ${editTarget.name} with the current path?`)
    ) {
      return;
    }
    saveTemplateMutation.mutate(
      {
        ...(editTarget !== null
          ? { templateId: editTarget.id, expectedVersion: editTarget.version }
          : {}),
        name,
        description,
        trackKeys: tracks.map(({ key }) => key),
        edges: draftEdges,
        nodes: draftNodes,
        startTrackKeys: draftStartTrackKeys,
        endTrackKeys: draftEndTrackKeys,
      },
      {
        onSuccess: () => {
          setTemplateFormMode(null);
          setTemplateEditTarget(null);
          setTemplateName('');
          setTemplateDescription('');
          setAnnouncement(
            editing
              ? `${name} was updated in the roadmap template library.`
              : `${name} was added to the roadmap template library.`,
          );
          window.requestAnimationFrame(() => {
            if (editing) templateSelect.current?.focus();
            else templateCreateToggle.current?.focus();
          });
        },
      },
    );
  };

  const removeSelectedTemplate = () => {
    if (
      selectedTemplate === undefined ||
      !window.confirm(`Delete ${selectedTemplate.name}? This cannot be undone.`)
    ) {
      return;
    }
    deleteTemplateMutation.mutate(
      { templateId: selectedTemplate.id, expectedVersion: selectedTemplate.version },
      {
        onSuccess: () => {
          setSelectedTemplateId('');
          setAnnouncement(`${selectedTemplate.name} was deleted from the template library.`);
          window.requestAnimationFrame(() => templateSelect.current?.focus());
        },
      },
    );
  };

  if (roadmapQuery.isPending) {
    return (
      <section id={editorId} className="admin-roadmap-editor admin-roadmap-state" aria-busy="true">
        Loading roadmap…
      </section>
    );
  }
  if (roadmapQuery.isError && roadmapQuery.data === undefined) {
    return (
      <section id={editorId} className="admin-roadmap-editor admin-roadmap-state" role="alert">
        <h4>Could not load the roadmap</h4>
        <p>The current path is still unchanged.</p>
        <button
          className="admin-action admin-action-secondary"
          type="button"
          onClick={() => void retryLoad()}
        >
          Try again
        </button>
      </section>
    );
  }

  return (
    <section
      id={editorId}
      className="admin-roadmap-editor"
      aria-labelledby={`roadmap-${user.userId}`}
    >
      <header className="admin-roadmap-heading">
        <div>
          <p className="article-kicker">Learning path</p>
          <h4 ref={heading} id={`roadmap-${user.userId}`} tabIndex={-1}>
            Roadmap for {user.displayName}
          </h4>
          <p>
            Move tracks anywhere on the canvas. Select an output dot, then an input dot, to draw a
            connection.
          </p>
        </div>
        <div className="admin-roadmap-actions">
          <button
            className="admin-action admin-action-secondary"
            type="button"
            disabled={!hasChanges || mutationPending}
            onClick={() => {
              resetDraft('Unsaved roadmap changes were discarded.');
            }}
          >
            Discard
          </button>
          <button
            className="admin-action admin-action-primary"
            type="button"
            aria-label={`Save roadmap for ${user.displayName}`}
            disabled={!hasChanges || mutationPending || !hasCompletePath}
            onClick={() => {
              saveRoadmap();
            }}
          >
            {mutation.isPending ? 'Saving…' : 'Save roadmap'}
          </button>
        </div>
      </header>

      <div className="admin-roadmap-template-controls">
        <div>
          <div
            className="admin-roadmap-template-label"
            id={`roadmap-template-label-${user.userId}`}
          >
            Roadmap template
          </div>
          <p>Apply a saved path and its track selection in one step.</p>
        </div>
        {templatesQuery.isError ? (
          <div className="admin-inline-error" role="alert">
            <span>Could not load roadmap templates.</span>
            <button
              type="button"
              onClick={() => {
                void templatesQuery.refetch().then((result) => {
                  if (result.isSuccess) {
                    window.requestAnimationFrame(() => templateSelect.current?.focus());
                  }
                });
              }}
            >
              Try again
            </button>
          </div>
        ) : (
          <div className="admin-roadmap-template-action">
            <select
              ref={templateSelect}
              id={`roadmap-template-${user.userId}`}
              aria-labelledby={`roadmap-template-label-${user.userId}`}
              value={selectedTemplateId}
              disabled={
                templatesQuery.isPending ||
                mutationPending ||
                hasChanges ||
                templateFormMode === 'edit'
              }
              onChange={(event) => {
                setSelectedTemplateId(event.target.value);
                templateMutation.reset();
                saveTemplateMutation.reset();
                deleteTemplateMutation.reset();
              }}
            >
              <option value="">
                {templatesQuery.isPending
                  ? 'Loading templates…'
                  : templatesQuery.data.length === 0
                    ? 'No templates available'
                    : 'Choose a template'}
              </option>
              {templatesQuery.data?.map((template) => (
                <option key={template.id} value={template.id}>
                  {template.name} · {template.trackCount} tracks
                </option>
              ))}
            </select>
            <button
              className="admin-action admin-action-secondary"
              type="button"
              aria-label={`Apply selected roadmap template to ${user.displayName}`}
              disabled={selectedTemplateId === '' || mutationPending || hasChanges}
              onClick={applySelectedTemplate}
            >
              {templateMutation.isPending ? 'Applying…' : 'Apply template'}
            </button>
            <button
              className="admin-action admin-action-secondary"
              type="button"
              aria-label="Replace selected template with current roadmap path"
              disabled={selectedTemplate === undefined || mutationPending || !hasCompletePath}
              onClick={() => {
                if (selectedTemplate === undefined) return;
                setTemplateName(selectedTemplate.name);
                setTemplateDescription(selectedTemplate.description);
                setTemplateEditTarget(selectedTemplate);
                setTemplateFormMode('edit');
              }}
            >
              Edit template
            </button>
            <button
              className="admin-action admin-action-secondary"
              type="button"
              aria-label="Delete selected roadmap template"
              disabled={selectedTemplate === undefined || mutationPending}
              onClick={removeSelectedTemplate}
            >
              {deleteTemplateMutation.isPending ? 'Deleting…' : 'Delete template'}
            </button>
          </div>
        )}
        <button
          ref={templateCreateToggle}
          className="admin-action admin-action-secondary"
          type="button"
          aria-label="Save current roadmap path as a new template"
          aria-expanded={templateFormMode === 'create'}
          disabled={mutationPending || !hasCompletePath}
          onClick={() => {
            if (templateFormMode === 'create') {
              setTemplateFormMode(null);
            } else {
              setTemplateEditTarget(null);
              setTemplateName('');
              setTemplateDescription('');
              setTemplateFormMode('create');
            }
          }}
        >
          Save current path as template
        </button>
        {templateFormMode !== null ? (
          <form
            className="admin-roadmap-template-form"
            onSubmit={(event) => {
              event.preventDefault();
              saveCurrentPathAsTemplate();
            }}
          >
            <label>
              <span>Template name</span>
              <input
                aria-label="Template name"
                required
                maxLength={120}
                value={templateName}
                onChange={(event) => {
                  setTemplateName(event.target.value);
                }}
              />
            </label>
            <label>
              <span>Description</span>
              <textarea
                aria-label="Template description"
                maxLength={500}
                value={templateDescription}
                onChange={(event) => {
                  setTemplateDescription(event.target.value);
                }}
              />
            </label>
            <button
              className="admin-action admin-action-primary"
              type="submit"
              aria-label={
                templateFormMode === 'edit'
                  ? 'Save changes to selected roadmap template'
                  : 'Create roadmap template from current path'
              }
              disabled={
                templateName.trim() === '' || !hasCompletePath || saveTemplateMutation.isPending
              }
            >
              {saveTemplateMutation.isPending
                ? 'Saving…'
                : templateFormMode === 'edit'
                  ? 'Save template'
                  : 'Create template'}
            </button>
            {!hasCompletePath ? (
              <p role="alert">Connect every track between Start and End before saving.</p>
            ) : null}
          </form>
        ) : null}
        {hasChanges ? (
          <p className="admin-roadmap-template-note">
            Save or discard edits before applying a template.
          </p>
        ) : null}
        {templateMutation.isError ? (
          <p className="admin-inline-error" role="alert">
            {templateApplyErrorCopy(templateMutation.error)}
            {templateMutation.error instanceof RoadmapTemplateApiError &&
            templateMutation.error.code === 'ROADMAP_CONCURRENT_UPDATE' ? (
              <button type="button" onClick={() => void reloadLatest()}>
                Reload latest
              </button>
            ) : null}
          </p>
        ) : null}
        {saveTemplateMutation.isError || deleteTemplateMutation.isError ? (
          <p className="admin-inline-error" role="alert">
            The template library changed or the current path could not be saved. Refresh the
            templates and try again.
          </p>
        ) : null}
      </div>

      <p className="visually-hidden" role="status" aria-live="polite">
        {announcement}
      </p>
      <div
        className={`admin-roadmap-validity${hasCompletePath ? ' is-valid' : ''}`}
        role={hasCompletePath ? 'status' : 'alert'}
      >
        {hasCompletePath ? (
          <span>Every track is connected between Start and End.</span>
        ) : (
          <span>Connect Start and End so every granted track belongs to the roadmap.</span>
        )}
      </div>
      {editorError === null ? null : (
        <div className="admin-inline-error" role="alert">
          {editorError}
        </div>
      )}
      {connectingFrom === null ? null : (
        <div className="admin-roadmap-connection-guidance" role="status">
          Connecting from <strong>{nodeTitle(connectingFrom, trackByKey)}</strong>. Select the input
          dot on the destination card or cancel. Unavailable destinations would duplicate a
          connection or create a cycle.
          <button
            type="button"
            onClick={() => {
              setConnectingFrom(null);
            }}
          >
            Cancel
          </button>
        </div>
      )}

      <div className="admin-roadmap-toolbar">
        <div className="admin-roadmap-view-controls" role="group" aria-label="Roadmap edit history">
          <button
            type="button"
            disabled={pastDrafts.length === 0 || mutationPending}
            onClick={undo}
          >
            Undo
          </button>
          <button
            type="button"
            disabled={futureDrafts.length === 0 || mutationPending}
            onClick={redo}
          >
            Redo
          </button>
          <button
            type="button"
            disabled={mutationPending || sameRoadmapNodePositions(draftNodes, autoLayoutNodes)}
            onClick={autoLayout}
          >
            Auto layout
          </button>
        </div>
        <div
          className="admin-roadmap-view-controls"
          role="group"
          aria-label="Roadmap zoom controls"
        >
          <button
            type="button"
            aria-label="Zoom out"
            disabled={zoom <= minimumZoom}
            onClick={() => {
              changeZoom(-zoomStep);
            }}
          >
            −
          </button>
          <output aria-live="polite">{String(Math.round(zoom * 100))}%</output>
          <button
            type="button"
            aria-label="Zoom in"
            disabled={zoom >= maximumZoom}
            onClick={() => {
              changeZoom(zoomStep);
            }}
          >
            +
          </button>
          <button
            type="button"
            disabled={zoom === 1}
            onClick={() => {
              setZoom(1);
            }}
          >
            Reset zoom
          </button>
          <button type="button" onClick={fitRoadmap}>
            Fit screen
          </button>
        </div>
      </div>

      <section
        ref={canvasViewport}
        className="admin-roadmap-scroll"
        tabIndex={0}
        aria-label="Roadmap graph"
      >
        <div
          className="admin-roadmap-zoom-surface"
          style={{ width: canvasWidth * zoom, height: canvasHeight * zoom }}
        >
          <div
            ref={canvas}
            className={`admin-roadmap-canvas${connectingFrom === null ? '' : ' is-connecting'}`}
            style={
              {
                width: canvasWidth,
                height: canvasHeight,
                transform: `scale(${String(zoom)})`,
                '--roadmap-hit-scale': String(1 / zoom),
              } as CSSProperties
            }
          >
            <svg
              className="admin-roadmap-lines"
              viewBox={`0 0 ${String(canvasWidth)} ${String(canvasHeight)}`}
              aria-label="Roadmap connections"
            >
              <defs>
                <marker
                  id={markerId}
                  markerWidth="9"
                  markerHeight="9"
                  refX="8"
                  refY="4.5"
                  orient="auto"
                  markerUnits="strokeWidth"
                >
                  <path d="M 0 0 L 9 4.5 L 0 9 z" />
                </marker>
              </defs>
              {visualConnections.map((connection) => {
                const from = visualNodePosition(
                  connection.from,
                  positions,
                  canvasWidth,
                  canvasHeight,
                );
                const to = visualNodePosition(connection.to, positions, canvasWidth, canvasHeight);
                if (from === undefined || to === undefined) return null;
                const fromX = from.x + from.width;
                const fromY = from.y + from.height / 2;
                const toX = to.x;
                const toY = to.y + to.height / 2;
                const bend = Math.max(70, Math.abs(toX - fromX) * 0.45);
                const path = `M ${String(fromX)} ${String(fromY)} C ${String(fromX + bend)} ${String(fromY)}, ${String(toX - bend)} ${String(toY)}, ${String(toX)} ${String(toY)}`;
                const fromTitle = nodeTitle(connection.from, trackByKey);
                const toTitle = nodeTitle(connection.to, trackByKey);
                const label = `Remove connection from ${fromTitle} to ${toTitle}`;
                return (
                  <g key={`${connection.kind}:${connection.from}->${connection.to}`}>
                    <path className="admin-roadmap-line" d={path} markerEnd={`url(#${markerId})`} />
                    <path
                      className="admin-roadmap-line-hitbox"
                      d={path}
                      style={{ strokeWidth: 44 / zoom }}
                      role="button"
                      tabIndex={0}
                      aria-label={`Select arrow: ${label}`}
                      aria-disabled={mutationPending}
                      onClick={() => {
                        if (!mutationPending) remove(connection);
                      }}
                      onKeyDown={(event: KeyboardEvent<SVGPathElement>) => {
                        if (!mutationPending && (event.key === 'Enter' || event.key === ' ')) {
                          event.preventDefault();
                          remove(connection);
                        }
                      }}
                    />
                  </g>
                );
              })}
            </svg>

            <article
              aria-label="Start roadmap terminal"
              className="admin-roadmap-terminal admin-roadmap-terminal-start"
            >
              <strong>Start</strong>
              <button
                type="button"
                className={`admin-roadmap-port admin-roadmap-port-output${connectingFrom === startNodeKey ? ' is-active' : ''}`}
                disabled={mutationPending}
                aria-label={
                  connectingFrom === startNodeKey
                    ? 'Cancel connection from Start'
                    : 'Start connection from Start'
                }
                onClick={() => {
                  setConnectingFrom(connectingFrom === startNodeKey ? null : startNodeKey);
                  setEditorError(null);
                }}
              />
            </article>

            <article
              aria-label="End roadmap terminal"
              className="admin-roadmap-terminal admin-roadmap-terminal-end"
            >
              <button
                type="button"
                className="admin-roadmap-port admin-roadmap-port-input"
                aria-label={
                  connectingFrom === null
                    ? 'Connect into End'
                    : `Connect ${nodeTitle(connectingFrom, trackByKey)} to End`
                }
                disabled={
                  mutationPending ||
                  connectingFrom === null ||
                  connectingFrom === startNodeKey ||
                  draftEndTrackKeys.includes(connectingFrom) ||
                  draftEdges.some(({ fromTrackKey }) => fromTrackKey === connectingFrom)
                }
                onClick={() => {
                  if (connectingFrom !== null && connectingFrom !== startNodeKey) {
                    connectToEnd(connectingFrom);
                  }
                }}
              />
              <strong>End</strong>
            </article>

            {tracks.map((track) => {
              const position = positions.get(track.key) ?? { trackKey: track.key, x: 0, y: 0 };
              return (
                <article
                  key={track.key}
                  aria-label={`${track.title} roadmap node`}
                  className={`admin-roadmap-node${dragging?.trackKey === track.key ? ' is-dragging' : ''}`}
                  style={{
                    left: position.x,
                    top: position.y,
                    width: nodeWidth,
                    height: nodeHeight,
                  }}
                  onPointerDown={(event) => {
                    if (
                      mutationPending ||
                      (event.target as Element).closest('button') !== null ||
                      canvas.current === null
                    )
                      return;
                    const bounds = canvas.current.getBoundingClientRect();
                    event.currentTarget.setPointerCapture(event.pointerId);
                    dragStartDraft.current = currentDraft;
                    setDragging({
                      trackKey: track.key,
                      pointerId: event.pointerId,
                      offsetX: (event.clientX - bounds.left) / zoom - position.x,
                      offsetY: (event.clientY - bounds.top) / zoom - position.y,
                    });
                    event.preventDefault();
                  }}
                  onPointerMove={(event: PointerEvent<HTMLElement>) => {
                    if (
                      dragging?.trackKey !== track.key ||
                      dragging.pointerId !== event.pointerId ||
                      canvas.current === null
                    )
                      return;
                    const bounds = canvas.current.getBoundingClientRect();
                    const nextX = clamp(
                      (event.clientX - bounds.left) / zoom - dragging.offsetX,
                      0,
                      Math.min(canvasWidth - nodeWidth, maximumNodeCoordinate),
                    );
                    const nextY = clamp(
                      (event.clientY - bounds.top) / zoom - dragging.offsetY,
                      0,
                      Math.min(canvasHeight - nodeHeight, maximumNodeCoordinate),
                    );
                    if (Math.round(nextX) === position.x && Math.round(nextY) === position.y)
                      return;
                    if (dragStartDraft.current !== null) {
                      rememberDraft(dragStartDraft.current);
                      dragStartDraft.current = null;
                    }
                    updatePosition(track.key, nextX, nextY);
                  }}
                  onPointerUp={(event) => {
                    if (dragging?.pointerId === event.pointerId) {
                      event.currentTarget.releasePointerCapture(event.pointerId);
                      setDragging(null);
                      dragStartDraft.current = null;
                      setAnnouncement(`${track.title} position changed.`);
                    }
                  }}
                  onPointerCancel={(event) => {
                    if (dragging?.pointerId === event.pointerId) {
                      setDragging(null);
                      dragStartDraft.current = null;
                    }
                  }}
                >
                  <button
                    type="button"
                    className="admin-roadmap-port admin-roadmap-port-input"
                    aria-label={
                      connectingFrom === null
                        ? `Connect into ${track.title}`
                        : `Place ${track.title} after ${nodeTitle(connectingFrom, trackByKey)}`
                    }
                    disabled={
                      mutationPending ||
                      connectingFrom === null ||
                      (connectingFrom === startNodeKey
                        ? draftStartTrackKeys.includes(track.key) ||
                          draftEdges.some(({ toTrackKey }) => toTrackKey === track.key)
                        : !canConnectRoadmapTracks(draftEdges, connectingFrom, track.key))
                    }
                    onClick={() => {
                      if (connectingFrom !== null) connect(connectingFrom, track.key);
                    }}
                  />
                  <div className="admin-roadmap-node-copy">
                    <strong>{track.title}</strong>
                    <span className="admin-roadmap-node-role">Track</span>
                  </div>
                  <span className="admin-roadmap-drag-label">Drag to move</span>
                  <button
                    type="button"
                    className={`admin-roadmap-port admin-roadmap-port-output${connectingFrom === track.key ? ' is-active' : ''}`}
                    disabled={mutationPending}
                    aria-label={
                      connectingFrom === track.key
                        ? `Cancel connection from ${track.title}`
                        : `Start connection from ${track.title}`
                    }
                    onClick={() => {
                      setConnectingFrom(connectingFrom === track.key ? null : track.key);
                      setEditorError(null);
                    }}
                  />
                </article>
              );
            })}
          </div>
        </div>
      </section>

      <p className="admin-roadmap-delete-hint">
        Select an arrow on the canvas to remove it. Moving a card or changing a connection is
        published only after Save roadmap.
      </p>

      {mutation.isError ? (
        <div className="admin-inline-error" role="alert">
          <span>{roadmapErrorCopy(mutation.error)}</span>
          {mutation.error instanceof AdminRoadmapApiError &&
          mutation.error.code === 'ROADMAP_CONCURRENT_UPDATE' ? (
            <button type="button" onClick={() => void reloadLatest()}>
              Reload latest
            </button>
          ) : requiresExternalRecovery(mutation.error) ? null : (
            <button
              type="button"
              onClick={() => {
                saveRoadmap(true);
              }}
            >
              Try again
            </button>
          )}
        </div>
      ) : null}
    </section>
  );
}

function clamp(value: number, minimum: number, maximum: number) {
  return Math.max(minimum, Math.min(maximum, value));
}

function sameStringSet(left: readonly string[], right: readonly string[]) {
  return left.length === right.length && left.every((value) => right.includes(value));
}

function inferTerminalKeys(tracks: readonly EditorTrack[], edges: readonly RoadmapEdge[]) {
  const incoming = new Set(edges.map(({ toTrackKey }) => toTrackKey));
  const outgoing = new Set(edges.map(({ fromTrackKey }) => fromTrackKey));
  return {
    startTrackKeys: tracks.map(({ key }) => key).filter((key) => !incoming.has(key)),
    endTrackKeys: tracks.map(({ key }) => key).filter((key) => !outgoing.has(key)),
  };
}

function nodeTitle(nodeKey: string, trackByKey: ReadonlyMap<string, EditorTrack>) {
  if (nodeKey === startNodeKey) return 'Start';
  if (nodeKey === endNodeKey) return 'End';
  return trackByKey.get(nodeKey)?.title ?? nodeKey;
}

function visualNodePosition(
  nodeKey: string,
  positions: ReadonlyMap<string, RoadmapNodePosition>,
  canvasWidth: number,
  canvasHeight: number,
):
  | { readonly x: number; readonly y: number; readonly width: number; readonly height: number }
  | undefined {
  if (nodeKey === startNodeKey) {
    return { x: 22, y: 22, width: terminalSize, height: terminalSize };
  }
  if (nodeKey === endNodeKey) {
    return {
      x: canvasWidth - terminalSize - 22,
      y: canvasHeight - terminalSize - 22,
      width: terminalSize,
      height: terminalSize,
    };
  }
  const position = positions.get(nodeKey);
  return position === undefined
    ? undefined
    : { x: position.x, y: position.y, width: nodeWidth, height: nodeHeight };
}

function focusHeading(heading: { readonly current: HTMLHeadingElement | null }) {
  window.requestAnimationFrame(() => heading.current?.focus());
}

function roadmapErrorCopy(error: Error) {
  if (!(error instanceof AdminRoadmapApiError)) return 'Could not save the roadmap.';
  if (error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE') {
    return 'Track access changed. The latest access and roadmap are being loaded.';
  }
  if (error.code === 'USER_NOT_ACTIVE') {
    return 'This account is no longer active. Registered users are being refreshed.';
  }
  if (error.code === 'ROADMAP_CYCLE') return 'A roadmap cannot contain a cycle.';
  if (error.code === 'ROADMAP_ENDPOINTS_REQUIRED') {
    return 'Every track must be connected between Start and End.';
  }
  if (error.code === 'INVALID_ROADMAP') return 'This roadmap is invalid.';
  if (error.status === 401 || error.status === 403) return 'Administrator access is required.';
  if (error.status === 404) return 'The user or one of the granted tracks is no longer available.';
  if (error.code === 'ROADMAP_CONCURRENT_UPDATE') {
    return 'The roadmap changed elsewhere. Reload it before editing again.';
  }
  return 'Could not save the roadmap.';
}

function templateApplyErrorCopy(error: Error) {
  if (!(error instanceof RoadmapTemplateApiError)) {
    return 'The template could not be applied. The current roadmap was not changed.';
  }
  if (error.code === 'ROADMAP_CONCURRENT_UPDATE') {
    return 'The roadmap changed elsewhere. Reload it before applying the template.';
  }
  if (
    error.code === 'ROADMAP_TEMPLATE_NOT_FOUND' ||
    error.code === 'ROADMAP_TEMPLATE_CONCURRENT_UPDATE'
  ) {
    return 'The selected template changed or was removed. Choose the latest template and try again.';
  }
  if (error.code === 'USER_NOT_ACTIVE' || error.code === 'USER_NOT_FOUND') {
    return 'This account is no longer available. Registered users are being refreshed.';
  }
  if (error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' || error.code === 'TRACK_NOT_FOUND') {
    return 'Available tracks changed. Track access and the roadmap are being refreshed.';
  }
  if (error.status === 401 || error.status === 403) return 'Administrator access is required.';
  return 'The template could not be applied. The current roadmap was not changed.';
}

function requiresExternalRecovery(error: Error) {
  return (
    error instanceof AdminRoadmapApiError &&
    (error.status === 401 ||
      error.status === 403 ||
      error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' ||
      error.code === 'TRACK_NOT_FOUND' ||
      error.code === 'USER_NOT_ACTIVE' ||
      error.code === 'USER_NOT_FOUND')
  );
}
