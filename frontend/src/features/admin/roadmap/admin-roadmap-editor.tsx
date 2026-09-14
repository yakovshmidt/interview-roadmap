import { useEffect, useId, useMemo, useRef, useState, type DragEvent } from 'react';

import {
  buildRoadmapStages,
  canConnectRoadmapTracks,
  sameRoadmapEdges,
  sortRoadmapEdges,
  type RoadmapEdge,
} from '../../roadmap/roadmap-graph';
import type { AdminUser, TrackGrantOption } from '../users/admin-users';
import {
  AdminRoadmapApiError,
  type AdminRoadmapProblemCode,
  useAdminRoadmap,
  useReplaceAdminRoadmap,
} from './admin-roadmap';

type EditorTrack = {
  readonly key: string;
  readonly title: string;
};

const stageHeight = 184;
const graphPadding = 28;
const nodeHalfHeight = 62;

export function AdminRoadmapEditor({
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
  const roadmapQuery = useAdminRoadmap(user.userId);
  const mutation = useReplaceAdminRoadmap(user.userId);
  const [draftOverride, setDraftOverride] = useState<readonly RoadmapEdge[] | null>(null);
  const [connectingFrom, setConnectingFrom] = useState<string | null>(null);
  const [draggingTrack, setDraggingTrack] = useState<string | null>(null);
  const [announcement, setAnnouncement] = useState('');
  const heading = useRef<HTMLHeadingElement>(null);

  const serverEdges = useMemo(
    () =>
      (roadmapQuery.data?.edges ?? []).filter(
        (edge) => trackKeys.has(edge.fromTrackKey) && trackKeys.has(edge.toTrackKey),
      ),
    [roadmapQuery.data, trackKeys],
  );

  const draftEdges = (draftOverride ?? serverEdges).filter(
    (edge) => trackKeys.has(edge.fromTrackKey) && trackKeys.has(edge.toTrackKey),
  );
  const hasChanges = !sameRoadmapEdges(draftEdges, serverEdges);

  useEffect(() => {
    onDirtyChange(hasChanges);
  }, [hasChanges, onDirtyChange]);

  useEffect(() => {
    onPendingChange(mutation.isPending);
  }, [mutation.isPending, onPendingChange]);
  const trackByKey = new Map(tracks.map((track) => [track.key, track]));
  const stages = buildRoadmapStages(tracks, draftEdges);
  const maxStageSize = Math.max(1, ...stages.map((stage) => stage.tracks.length));
  const graphWidth = Math.max(760, maxStageSize * 260);
  const graphHeight = Math.max(stageHeight, stages.length * stageHeight);
  const markerId = `roadmap-arrow-${useId().replaceAll(':', '')}`;
  const positions = new Map<string, { readonly x: number; readonly y: number }>();
  const stageByTrack = new Map<string, number>();
  stages.forEach((stage, stageIndex) => {
    stage.tracks.forEach((track, trackIndex) => {
      stageByTrack.set(track.key, stageIndex);
      positions.set(track.key, {
        x:
          graphPadding +
          ((trackIndex + 0.5) * (graphWidth - graphPadding * 2)) / stage.tracks.length,
        y: stageIndex * stageHeight + stageHeight / 2,
      });
    });
  });
  const skipEdgeIndex = new Map<string, number>();
  draftEdges
    .filter(
      (edge) =>
        (stageByTrack.get(edge.toTrackKey) ?? 0) - (stageByTrack.get(edge.fromTrackKey) ?? 0) > 1,
    )
    .forEach((edge, index) => {
      skipEdgeIndex.set(`${edge.fromTrackKey}->${edge.toTrackKey}`, index);
    });

  const updateDraft = (edges: readonly RoadmapEdge[]) => {
    const nextEdges = sortRoadmapEdges(edges, tracks);
    setDraftOverride(nextEdges);
    onDirtyChange(!sameRoadmapEdges(nextEdges, serverEdges));
  };

  const focusHeading = () => {
    window.requestAnimationFrame(() => {
      heading.current?.focus();
    });
  };

  const connect = (fromTrackKey: string, toTrackKey: string) => {
    const from = trackByKey.get(fromTrackKey);
    const to = trackByKey.get(toTrackKey);
    if (from === undefined || to === undefined) return;
    if (!canConnectRoadmapTracks(draftEdges, fromTrackKey, toTrackKey)) {
      setAnnouncement(
        fromTrackKey === toTrackKey
          ? 'Choose a different destination track.'
          : `Cannot connect ${from.title} to ${to.title}. The connection already exists or would create a cycle.`,
      );
      return;
    }
    updateDraft([...draftEdges, { fromTrackKey, toTrackKey }]);
    setConnectingFrom(null);
    setAnnouncement(`${from.title} now leads to ${to.title}. Save the roadmap to publish it.`);
  };

  const remove = (edge: RoadmapEdge) => {
    updateDraft(
      draftEdges.filter(
        (candidate) =>
          candidate.fromTrackKey !== edge.fromTrackKey || candidate.toTrackKey !== edge.toTrackKey,
      ),
    );
    setAnnouncement(
      `${trackByKey.get(edge.fromTrackKey)?.title ?? edge.fromTrackKey} no longer leads to ${trackByKey.get(edge.toTrackKey)?.title ?? edge.toTrackKey}. Save the roadmap to publish it.`,
    );
  };

  const saveRoadmap = (restoreFocus = false) => {
    if (roadmapQuery.data === undefined) return;
    setAnnouncement('');
    mutation.mutate(
      {
        version: roadmapQuery.data.version,
        edges: sortRoadmapEdges(draftEdges, tracks),
        nodes: roadmapQuery.data.nodes,
      },
      {
        onError: (error) => {
          if (error instanceof AdminRoadmapApiError) {
            onRecoveryFocus(error.code);
            if (restoreFocus && !requiresExternalRecovery(error)) focusHeading();
          } else if (restoreFocus) {
            focusHeading();
          }
        },
        onSuccess: () => {
          setDraftOverride(null);
          onDirtyChange(false);
          setAnnouncement(`Roadmap saved for ${user.displayName}.`);
          if (restoreFocus) focusHeading();
        },
      },
    );
  };

  const reloadLatest = async () => {
    const result = await roadmapQuery.refetch();
    if (!result.isSuccess) return;
    mutation.reset();
    setDraftOverride(null);
    onDirtyChange(false);
    setConnectingFrom(null);
    setAnnouncement(`Latest roadmap loaded for ${user.displayName}.`);
    focusHeading();
  };

  const retryLoad = async () => {
    const result = await roadmapQuery.refetch();
    if (!result.isSuccess) return;
    mutation.reset();
    focusHeading();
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
          onClick={() => {
            void retryLoad();
          }}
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
            Drag one track onto another to place it before that track, or use the connection
            buttons. Tracks on the same row can be studied in parallel.
          </p>
        </div>
        <div className="admin-roadmap-actions">
          <button
            className="admin-action admin-action-secondary"
            type="button"
            disabled={!hasChanges || mutation.isPending}
            onClick={() => {
              setDraftOverride(null);
              onDirtyChange(false);
              setConnectingFrom(null);
              setAnnouncement('Unsaved roadmap changes were discarded.');
            }}
          >
            Discard
          </button>
          <button
            className="admin-action admin-action-primary"
            type="button"
            aria-label={`Save roadmap for ${user.displayName}`}
            disabled={!hasChanges || mutation.isPending}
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

      {connectingFrom === null ? null : (
        <p className="admin-roadmap-connection-guidance" id={`connection-help-${user.userId}`}>
          Choose what comes after {trackByKey.get(connectingFrom)?.title ?? 'the selected track'}.
          Unavailable destinations would duplicate a connection or create a cycle.
        </p>
      )}

      <section className="admin-roadmap-scroll" tabIndex={0} aria-label="Roadmap graph">
        <div className="admin-roadmap-graph" style={{ width: graphWidth, height: graphHeight }}>
          <svg
            className="admin-roadmap-lines"
            viewBox={`0 0 ${String(graphWidth)} ${String(graphHeight)}`}
            aria-hidden="true"
          >
            <defs>
              <marker
                id={markerId}
                markerWidth="8"
                markerHeight="8"
                refX="7"
                refY="4"
                orient="auto"
                markerUnits="strokeWidth"
              >
                <path d="M 0 0 L 8 4 L 0 8 z" />
              </marker>
            </defs>
            {draftEdges.map((edge) => {
              const from = positions.get(edge.fromTrackKey);
              const to = positions.get(edge.toTrackKey);
              if (from === undefined || to === undefined) return null;
              const startY = from.y + nodeHalfHeight;
              const endY = to.y - nodeHalfHeight;
              const midpoint = startY + (endY - startY) / 2;
              const edgeIdentity = `${edge.fromTrackKey}->${edge.toTrackKey}`;
              const skipIndex = skipEdgeIndex.get(edgeIdentity);
              const routeX =
                skipIndex === undefined
                  ? null
                  : skipIndex % 2 === 0
                    ? 14 + Math.floor(skipIndex / 2) * 12
                    : graphWidth - 14 - Math.floor(skipIndex / 2) * 12;
              const path =
                routeX === null
                  ? `M ${String(from.x)} ${String(startY)} C ${String(from.x)} ${String(midpoint)}, ${String(to.x)} ${String(midpoint)}, ${String(to.x)} ${String(endY)}`
                  : `M ${String(from.x)} ${String(startY)} C ${String(from.x)} ${String(startY + 28)}, ${String(routeX)} ${String(startY + 28)}, ${String(routeX)} ${String(startY + 56)} L ${String(routeX)} ${String(endY - 56)} C ${String(routeX)} ${String(endY - 28)}, ${String(to.x)} ${String(endY - 28)}, ${String(to.x)} ${String(endY)}`;
              return (
                <path
                  key={edgeIdentity}
                  className="admin-roadmap-line"
                  data-edge={edgeIdentity}
                  data-route={routeX === null ? 'adjacent' : 'skip'}
                  d={path}
                  markerEnd={`url(#${markerId})`}
                />
              );
            })}
          </svg>

          <ol className="admin-roadmap-stages" aria-label="Roadmap stages">
            {stages.map((stage, stageIndex) => (
              <li
                className="admin-roadmap-stage"
                key={stage.tracks.map(({ key }) => key).join('-')}
                style={{
                  top: stageIndex * stageHeight + 28,
                  gridTemplateColumns: `repeat(${String(stage.tracks.length)}, minmax(0, 1fr))`,
                }}
              >
                {stage.tracks.map((track) => {
                  const connecting = connectingFrom !== null;
                  const isSource = connectingFrom === track.key;
                  const canConnect =
                    connectingFrom !== null &&
                    canConnectRoadmapTracks(draftEdges, connectingFrom, track.key);
                  const sourceTitle =
                    connectingFrom === null ? null : trackByKey.get(connectingFrom)?.title;
                  return (
                    <article
                      className={`admin-roadmap-node${draggingTrack === track.key ? ' is-dragging' : ''}`}
                      key={track.key}
                      draggable={!mutation.isPending}
                      onDragStart={(event) => {
                        event.dataTransfer.effectAllowed = 'link';
                        event.dataTransfer.setData('text/plain', track.key);
                        setDraggingTrack(track.key);
                      }}
                      onDragEnd={() => {
                        setDraggingTrack(null);
                      }}
                      onDragOver={(event) => {
                        if (
                          draggingTrack !== null &&
                          canConnectRoadmapTracks(draftEdges, draggingTrack, track.key)
                        ) {
                          event.preventDefault();
                          event.dataTransfer.dropEffect = 'link';
                        }
                      }}
                      onDrop={(event: DragEvent<HTMLElement>) => {
                        event.preventDefault();
                        const source =
                          event.dataTransfer.getData('text/plain') || draggingTrack || '';
                        setDraggingTrack(null);
                        connect(source, track.key);
                      }}
                    >
                      <strong>{track.title}</strong>
                      <span>
                        {stage.tracks.length > 1
                          ? 'Parallel stage'
                          : `Stage ${String(stageIndex + 1)}`}
                      </span>
                      <button
                        className="admin-roadmap-connect"
                        type="button"
                        aria-describedby={connecting ? `connection-help-${user.userId}` : undefined}
                        aria-label={
                          isSource
                            ? `Cancel connection from ${track.title}`
                            : connecting
                              ? `Place ${track.title} after ${sourceTitle ?? 'selected track'}`
                              : `Start connection from ${track.title}`
                        }
                        disabled={mutation.isPending || (connecting && !isSource && !canConnect)}
                        title={
                          connecting && !isSource && !canConnect
                            ? 'This connection already exists or would create a cycle.'
                            : undefined
                        }
                        onClick={() => {
                          if (isSource) {
                            setConnectingFrom(null);
                            setAnnouncement('Connection cancelled.');
                          } else if (connectingFrom !== null) {
                            connect(connectingFrom, track.key);
                          } else {
                            setConnectingFrom(track.key);
                            setAnnouncement(`Choose the track that comes after ${track.title}.`);
                          }
                        }}
                      >
                        {isSource
                          ? 'Cancel'
                          : connecting
                            ? `Place after ${sourceTitle ?? 'selected track'}`
                            : 'Connect'}
                      </button>
                    </article>
                  );
                })}
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="admin-roadmap-connections" aria-labelledby={`connections-${user.userId}`}>
        <h5 id={`connections-${user.userId}`}>Connections</h5>
        {draftEdges.length === 0 ? (
          <p>No connections yet. Unconnected tracks begin in parallel.</p>
        ) : (
          <ul>
            {draftEdges.map((edge) => (
              <li key={`${edge.fromTrackKey}-${edge.toTrackKey}`}>
                <span>
                  {trackByKey.get(edge.fromTrackKey)?.title ?? edge.fromTrackKey} →{' '}
                  {trackByKey.get(edge.toTrackKey)?.title ?? edge.toTrackKey}
                </span>
                <button
                  type="button"
                  disabled={mutation.isPending}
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

      {mutation.isError ? (
        <div className="admin-inline-error" role="alert">
          <span>{roadmapErrorCopy(mutation.error)}</span>
          {mutation.error instanceof AdminRoadmapApiError &&
          mutation.error.code === 'ROADMAP_CONCURRENT_UPDATE' ? (
            <button
              type="button"
              onClick={() => {
                void reloadLatest();
              }}
            >
              Reload latest
            </button>
          ) : mutation.error instanceof AdminRoadmapApiError &&
            (mutation.error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' ||
              mutation.error.code === 'TRACK_NOT_FOUND' ||
              mutation.error.code === 'USER_NOT_ACTIVE' ||
              mutation.error.code === 'USER_NOT_FOUND') ? null : (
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

function roadmapErrorCopy(error: Error) {
  if (!(error instanceof AdminRoadmapApiError)) return 'Could not save the roadmap.';
  if (error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE') {
    return 'Track access changed. The latest access and roadmap are being loaded.';
  }
  if (error.code === 'USER_NOT_ACTIVE') {
    return 'This account is no longer active. Registered users are being refreshed.';
  }
  if (error.code === 'ROADMAP_CYCLE' || error.code === 'INVALID_ROADMAP') {
    return 'This path is invalid. Remove the conflicting connection.';
  }
  if (error.status === 401 || error.status === 403) return 'Administrator access is required.';
  if (error.status === 404) return 'The user or one of the granted tracks is no longer available.';
  if (error.code === 'ROADMAP_CONCURRENT_UPDATE') {
    return 'The roadmap changed elsewhere. Reload it before editing again.';
  }
  return 'Could not save the roadmap.';
}

function requiresExternalRecovery(error: AdminRoadmapApiError) {
  return (
    error.status === 401 ||
    error.status === 403 ||
    error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' ||
    error.code === 'TRACK_NOT_FOUND' ||
    error.code === 'USER_NOT_ACTIVE' ||
    error.code === 'USER_NOT_FOUND'
  );
}
