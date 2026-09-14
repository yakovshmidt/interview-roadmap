import {
  useEffect,
  useId,
  useMemo,
  useRef,
  useState,
  type KeyboardEvent,
  type PointerEvent,
} from 'react';

import {
  buildRoadmapStages,
  canConnectRoadmapTracks,
  roadmapEndpoints,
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

/* eslint-disable react-a11y/prefer-tag-over-role -- SVG arrow paths are interactive and mirrored by native Remove buttons below the canvas. */

type EditorTrack = { readonly key: string; readonly title: string };
type DragState = {
  readonly trackKey: string;
  readonly pointerId: number;
  readonly offsetX: number;
  readonly offsetY: number;
};

const canvasWidth = 1120;
const canvasHeight = 720;
const nodeWidth = 230;
const nodeHeight = 112;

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
  const [draftEdgesOverride, setDraftEdgesOverride] = useState<readonly RoadmapEdge[] | null>(null);
  const [draftNodesOverride, setDraftNodesOverride] = useState<
    readonly RoadmapNodePosition[] | null
  >(null);
  const [connectingFrom, setConnectingFrom] = useState<string | null>(null);
  const [dragging, setDragging] = useState<DragState | null>(null);
  const [announcement, setAnnouncement] = useState('');
  const [editorError, setEditorError] = useState<string | null>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  const canvas = useRef<HTMLDivElement>(null);
  const markerId = `roadmap-arrow-${useId().replaceAll(':', '')}`;

  const serverEdges = useMemo(
    () =>
      (roadmapQuery.data?.edges ?? []).filter(
        (edge) => trackKeys.has(edge.fromTrackKey) && trackKeys.has(edge.toTrackKey),
      ),
    [roadmapQuery.data, trackKeys],
  );
  const fallbackNodes = useMemo(
    () => createDefaultPositions(tracks, serverEdges),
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
  const positions = new Map(draftNodes.map((node) => [node.trackKey, node]));
  const endpoints = roadmapEndpoints(tracks, draftEdges);
  const hasChanges =
    !sameRoadmapEdges(draftEdges, serverEdges) ||
    !sameRoadmapNodePositions(draftNodes, serverNodes);

  useEffect(() => {
    onDirtyChange(hasChanges);
  }, [hasChanges, onDirtyChange]);
  useEffect(() => {
    onPendingChange(mutation.isPending);
  }, [mutation.isPending, onPendingChange]);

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
    updateEdges([...draftEdges, { fromTrackKey, toTrackKey }]);
    setConnectingFrom(null);
    setEditorError(null);
    setAnnouncement(`${from.title} now leads to ${to.title}.`);
  };

  const remove = (edge: RoadmapEdge) => {
    updateEdges(
      draftEdges.filter(
        (candidate) =>
          candidate.fromTrackKey !== edge.fromTrackKey || candidate.toTrackKey !== edge.toTrackKey,
      ),
    );
    setEditorError(null);
    setAnnouncement('Connection removed.');
  };

  const saveRoadmap = (restoreFocus = false) => {
    if (roadmapQuery.data === undefined || !endpoints.valid) return;
    mutation.mutate(
      {
        version: roadmapQuery.data.version,
        edges: sortRoadmapEdges(draftEdges, tracks),
        nodes: draftNodes,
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
    setConnectingFrom(null);
    setDragging(null);
    setEditorError(null);
    mutation.reset();
    setAnnouncement(copy);
  };

  const reloadLatest = async () => {
    const result = await roadmapQuery.refetch();
    if (!result.isSuccess) return;
    resetDraft(`Latest roadmap loaded for ${user.displayName}.`);
    focusHeading(heading);
  };

  const retryLoad = async () => {
    const result = await roadmapQuery.refetch();
    if (!result.isSuccess) return;
    mutation.reset();
    focusHeading(heading);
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
            disabled={!hasChanges || mutation.isPending}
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
            disabled={!hasChanges || mutation.isPending || !endpoints.valid}
            onClick={() => {
              saveRoadmap();
            }}
          >
            {mutation.isPending ? 'Saving…' : 'Save roadmap'}
          </button>
        </div>
      </header>

      <p className="visually-hidden" role="status" aria-live="polite">
        {announcement}
      </p>
      <div
        className={`admin-roadmap-validity${endpoints.valid ? ' is-valid' : ''}`}
        role={endpoints.valid ? 'status' : 'alert'}
      >
        {endpoints.valid ? (
          <span>
            Start: {trackByKey.get(endpoints.starts[0] ?? '')?.title} · End:{' '}
            {trackByKey.get(endpoints.ends[0] ?? '')?.title}
          </span>
        ) : (
          <span>
            Connect all tracks into one acyclic path with exactly one Start and one End. Current:{' '}
            {String(endpoints.starts.length)} starts, {String(endpoints.ends.length)} ends.
          </span>
        )}
      </div>
      {editorError === null ? null : (
        <div className="admin-inline-error" role="alert">
          {editorError}
        </div>
      )}
      {connectingFrom === null ? null : (
        <div className="admin-roadmap-connection-guidance" role="status">
          Connecting from <strong>{trackByKey.get(connectingFrom)?.title}</strong>. Select the input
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

      <section className="admin-roadmap-scroll" tabIndex={0} aria-label="Roadmap graph">
        <div
          ref={canvas}
          className={`admin-roadmap-canvas${connectingFrom === null ? '' : ' is-connecting'}`}
          style={{ width: canvasWidth, height: canvasHeight }}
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
            {draftEdges.map((edge) => {
              const from = positions.get(edge.fromTrackKey);
              const to = positions.get(edge.toTrackKey);
              if (from === undefined || to === undefined) return null;
              const fromX = from.x + nodeWidth;
              const fromY = from.y + nodeHeight / 2;
              const toX = to.x;
              const toY = to.y + nodeHeight / 2;
              const bend = Math.max(70, Math.abs(toX - fromX) * 0.45);
              const path = `M ${String(fromX)} ${String(fromY)} C ${String(fromX + bend)} ${String(fromY)}, ${String(toX - bend)} ${String(toY)}, ${String(toX)} ${String(toY)}`;
              const label = `Remove connection from ${trackByKey.get(edge.fromTrackKey)?.title ?? edge.fromTrackKey} to ${trackByKey.get(edge.toTrackKey)?.title ?? edge.toTrackKey}`;
              return (
                <g key={`${edge.fromTrackKey}->${edge.toTrackKey}`}>
                  <path className="admin-roadmap-line" d={path} markerEnd={`url(#${markerId})`} />
                  <path
                    className="admin-roadmap-line-hitbox"
                    d={path}
                    role="button"
                    tabIndex={0}
                    aria-label={`Select arrow: ${label}`}
                    onClick={() => {
                      remove(edge);
                    }}
                    onKeyDown={(event: KeyboardEvent<SVGPathElement>) => {
                      if (event.key === 'Enter' || event.key === ' ') {
                        event.preventDefault();
                        remove(edge);
                      }
                    }}
                  />
                </g>
              );
            })}
          </svg>

          {tracks.map((track) => {
            const position = positions.get(track.key) ?? { trackKey: track.key, x: 0, y: 0 };
            const isStart = endpoints.starts.includes(track.key);
            const isEnd = endpoints.ends.includes(track.key);
            return (
              <article
                key={track.key}
                aria-label={`${track.title} roadmap node`}
                className={`admin-roadmap-node${dragging?.trackKey === track.key ? ' is-dragging' : ''}`}
                style={{ left: position.x, top: position.y, width: nodeWidth, height: nodeHeight }}
                onPointerDown={(event) => {
                  if (
                    (event.target as Element).closest('button') !== null ||
                    canvas.current === null
                  )
                    return;
                  const bounds = canvas.current.getBoundingClientRect();
                  event.currentTarget.setPointerCapture(event.pointerId);
                  setDragging({
                    trackKey: track.key,
                    pointerId: event.pointerId,
                    offsetX: event.clientX - bounds.left - position.x,
                    offsetY: event.clientY - bounds.top - position.y,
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
                  updatePosition(
                    track.key,
                    clamp(
                      event.clientX - bounds.left - dragging.offsetX,
                      0,
                      canvasWidth - nodeWidth,
                    ),
                    clamp(
                      event.clientY - bounds.top - dragging.offsetY,
                      0,
                      canvasHeight - nodeHeight,
                    ),
                  );
                }}
                onPointerUp={(event) => {
                  if (dragging?.pointerId === event.pointerId) {
                    event.currentTarget.releasePointerCapture(event.pointerId);
                    setDragging(null);
                    setAnnouncement(`${track.title} position changed.`);
                  }
                }}
              >
                <button
                  type="button"
                  className="admin-roadmap-port admin-roadmap-port-input"
                  aria-label={
                    connectingFrom === null
                      ? `Connect into ${track.title}`
                      : `Place ${track.title} after ${trackByKey.get(connectingFrom)?.title ?? 'selected track'}`
                  }
                  disabled={
                    connectingFrom === null ||
                    !canConnectRoadmapTracks(draftEdges, connectingFrom, track.key)
                  }
                  onClick={() => {
                    if (connectingFrom !== null) connect(connectingFrom, track.key);
                  }}
                />
                <div className="admin-roadmap-node-copy">
                  <strong>{track.title}</strong>
                  <span className="admin-roadmap-node-role">
                    {isStart ? (endpoints.valid ? 'Start' : 'Start candidate') : null}
                    {isStart && isEnd ? ' · ' : null}
                    {isEnd ? (endpoints.valid ? 'End' : 'End candidate') : null}
                    {!isStart && !isEnd ? 'Track' : null}
                  </span>
                </div>
                <span className="admin-roadmap-drag-label">Drag to move</span>
                <button
                  type="button"
                  className={`admin-roadmap-port admin-roadmap-port-output${connectingFrom === track.key ? ' is-active' : ''}`}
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
      </section>

      <section className="admin-roadmap-connections" aria-label="Connections">
        <h5>Connections</h5>
        {draftEdges.length === 0 ? (
          <p>No connections yet.</p>
        ) : (
          <ul>
            {draftEdges.map((edge) => (
              <li key={`${edge.fromTrackKey}->${edge.toTrackKey}`}>
                <span>
                  {trackByKey.get(edge.fromTrackKey)?.title ?? edge.fromTrackKey} →{' '}
                  {trackByKey.get(edge.toTrackKey)?.title ?? edge.toTrackKey}
                </span>
                <button
                  type="button"
                  aria-label={`Remove connection from ${trackByKey.get(edge.fromTrackKey)?.title ?? edge.fromTrackKey} to ${trackByKey.get(edge.toTrackKey)?.title ?? edge.toTrackKey}`}
                  onClick={() => {
                    remove(edge);
                  }}
                >
                  Remove
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <p className="admin-roadmap-delete-hint">
        Select an arrow to remove it. Moving a card or changing a connection is published only after
        Save roadmap.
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

function createDefaultPositions(
  tracks: readonly EditorTrack[],
  edges: readonly RoadmapEdge[],
): ReadonlyMap<string, RoadmapNodePosition> {
  const stages = buildRoadmapStages(tracks, edges);
  const positions = new Map<string, RoadmapNodePosition>();
  stages.forEach((stage, stageIndex) => {
    stage.tracks.forEach((track, trackIndex) => {
      const x = 40 + stageIndex * 270;
      const availableHeight = canvasHeight - nodeHeight - 80;
      const y =
        stage.tracks.length === 1
          ? (canvasHeight - nodeHeight) / 2
          : 40 + (trackIndex * availableHeight) / (stage.tracks.length - 1);
      positions.set(track.key, {
        trackKey: track.key,
        x: Math.round(Math.min(x, canvasWidth - nodeWidth)),
        y: Math.round(y),
      });
    });
  });
  return positions;
}

function clamp(value: number, minimum: number, maximum: number) {
  return Math.max(minimum, Math.min(maximum, value));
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
    return 'The roadmap must contain exactly one Start and one End.';
  }
  if (error.code === 'INVALID_ROADMAP') return 'This roadmap is invalid.';
  if (error.status === 401 || error.status === 403) return 'Administrator access is required.';
  if (error.status === 404) return 'The user or one of the granted tracks is no longer available.';
  if (error.code === 'ROADMAP_CONCURRENT_UPDATE') {
    return 'The roadmap changed elsewhere. Reload it before editing again.';
  }
  return 'Could not save the roadmap.';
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
