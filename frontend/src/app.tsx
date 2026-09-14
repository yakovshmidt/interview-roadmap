import { createElement, Fragment, useEffect, useRef, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Link, Navigate, useLocation, useParams } from 'react-router';

import { ChecklistItem } from './components/checklist-item';
import { SiteHeader } from './components/site-header';
import { hasTopicReader } from './content/algorithms';
import { useAuthSession } from './features/auth/auth-session';
import { LearnerTracksApiError, useLearnerTracks } from './features/catalog/learner-tracks';
import { type TopicSummary, type TrackSummary } from './features/catalog/public-tracks';
import { useDocumentTitle } from './features/navigation/use-document-title';
import { useTopicProgress } from './features/progress/use-topic-progress';
import {
  type LearnerProgressSummary,
  ProgressSummaryApiError,
  type TopicProgressState,
  type TrackProgressSummary,
  useProgressSummary,
} from './features/progress/use-progress-summary';
import { calculateProgressPercent } from './features/progress/progress';
import {
  RoadmapGraphApiError,
  type RoadmapEdge,
  useRoadmapGraph,
} from './features/roadmap/use-roadmap-graph';
import { buildRoadmapStages } from './features/roadmap/roadmap-graph';

export function App() {
  const sessionQuery = useAuthSession();
  const { trackKey } = useParams<{ readonly trackKey: string }>();

  if (sessionQuery.isPending) {
    return <RoadmapLoading copy="Checking access…" />;
  }
  if (sessionQuery.isError) {
    return (
      <RoadmapError copy="Could not check your access" retry={() => void sessionQuery.refetch()} />
    );
  }
  if (sessionQuery.data.authenticated && sessionQuery.data.status === 'ACTIVE') {
    return <LearnerRoadmap trackKey={trackKey} userId={sessionQuery.data.userId} />;
  }
  if (sessionQuery.data.authenticated) {
    return <Navigate replace to="/access-unavailable" />;
  }

  return <Navigate replace to="/" />;
}

function LearnerRoadmap({
  trackKey,
  userId,
}: {
  readonly trackKey: string | undefined;
  readonly userId: string;
}) {
  const tracksQuery = useLearnerTracks(userId);
  const roadmapQuery = useRoadmapGraph(
    userId,
    trackKey === undefined && tracksQuery.isSuccess && tracksQuery.data.length > 0,
  );
  const progressQuery = useProgressSummary(
    userId,
    tracksQuery.isSuccess && tracksQuery.data.length > 0,
  );
  const queryClient = useQueryClient();
  const { hash } = useLocation();
  const authorizationFailed =
    (tracksQuery.error instanceof LearnerTracksApiError &&
      (tracksQuery.error.status === 401 || tracksQuery.error.status === 403)) ||
    (progressQuery.error instanceof ProgressSummaryApiError &&
      (progressQuery.error.status === 401 || progressQuery.error.status === 403)) ||
    (roadmapQuery.error instanceof RoadmapGraphApiError &&
      (roadmapQuery.error.status === 401 || roadmapQuery.error.status === 403));

  useEffect(() => {
    if (authorizationFailed) {
      void queryClient.invalidateQueries({ queryKey: ['session'], exact: true });
    }
  }, [authorizationFailed, queryClient]);

  if (tracksQuery.isPending) {
    return <RoadmapLoading copy="Loading your roadmap…" />;
  }
  if (tracksQuery.isError) {
    if (authorizationFailed) {
      return <RoadmapLoading copy="Refreshing access…" />;
    }
    return (
      <RoadmapError copy="Could not load your roadmap" retry={() => void tracksQuery.refetch()} />
    );
  }
  if (tracksQuery.data.length === 0) {
    return <EmptyRoadmap />;
  }

  if (trackKey === undefined) {
    const legacyTrackKey = decodeTrackHash(hash);
    if (legacyTrackKey !== null && tracksQuery.data.some((track) => track.key === legacyTrackKey)) {
      return <Navigate replace to={`/roadmap/${legacyTrackKey}`} />;
    }
    if (roadmapQuery.isPending) {
      return <RoadmapLoading copy="Loading your roadmap…" />;
    }
    if (roadmapQuery.isError) {
      if (authorizationFailed) {
        return <RoadmapLoading copy="Refreshing access…" />;
      }
      return (
        <RoadmapError
          copy="Could not load your roadmap"
          retry={() => void roadmapQuery.refetch()}
        />
      );
    }
    return (
      <PreparationOverview
        tracks={tracksQuery.data}
        edges={roadmapQuery.data.edges}
        startTrackKeys={roadmapQuery.data.startTrackKeys}
        endTrackKeys={roadmapQuery.data.endTrackKeys}
        progress={progressQuery.data}
        progressPending={progressQuery.isPending}
        progressError={progressQuery.isError}
        retryProgress={() => void progressQuery.refetch()}
      />
    );
  }

  const selectedTrack = tracksQuery.data.find((track) => track.key === trackKey);
  if (selectedTrack === undefined) {
    return <TrackUnavailable />;
  }

  return (
    <TrackRoadmap
      track={selectedTrack}
      userId={userId}
      progress={progressQuery.data?.tracks.find(({ trackKey: key }) => key === trackKey)}
      progressPending={progressQuery.isPending}
      progressError={progressQuery.isError}
      retryProgress={() => void progressQuery.refetch()}
    />
  );
}

function decodeTrackHash(hash: string) {
  if (!hash.startsWith('#') || hash.length === 1) return null;
  try {
    return decodeURIComponent(hash.slice(1));
  } catch {
    return null;
  }
}

function RoadmapLoading({ copy }: { readonly copy: string }) {
  useDocumentTitle('Preparation Track | Blueprint');

  return (
    <main className="content-state" aria-busy="true">
      <PageHeading>{copy}</PageHeading>
    </main>
  );
}

function RoadmapError({ copy, retry }: { readonly copy: string; readonly retry: () => void }) {
  useDocumentTitle('Preparation Track | Blueprint');

  return (
    <main className="content-state" role="alert">
      <PageHeading>{copy}</PageHeading>
      <button type="button" onClick={retry}>
        Try again
      </button>
    </main>
  );
}

function EmptyRoadmap() {
  useDocumentTitle('Preparation Track | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="content-state">
        <PageHeading>No tracks yet</PageHeading>
        <p>Your assigned tracks will appear here.</p>
      </main>
    </>
  );
}

function PageHeading({ children, id }: { readonly children: ReactNode; readonly id?: string }) {
  const headingRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    headingRef.current?.focus();
  }, []);

  return (
    <h1 id={id} ref={headingRef} tabIndex={-1}>
      {children}
    </h1>
  );
}

const trackDescriptions: Readonly<Record<string, string>> = {
  algorithms: 'Build the problem-solving foundation for coding interviews.',
  'system-design': 'Learn to reason about scalable, reliable software systems.',
  behavioral: 'Prepare clear direct answers and evidence-based professional stories.',
  cv: 'Create a focused CV that communicates your experience and impact.',
  'job-search': 'Turn your preparation into a focused company and interview process.',
};

function PreparationOverview({
  tracks,
  edges,
  startTrackKeys,
  endTrackKeys,
  progress,
  progressPending,
  progressError,
  retryProgress,
}: {
  readonly tracks: readonly TrackSummary[];
  readonly edges: readonly RoadmapEdge[];
  readonly startTrackKeys: readonly string[];
  readonly endTrackKeys: readonly string[];
  readonly progress: LearnerProgressSummary | undefined;
  readonly progressPending: boolean;
  readonly progressError: boolean;
  readonly retryProgress: () => void;
}) {
  useDocumentTitle('Preparation Track | Blueprint');

  const visibleStages = buildRoadmapStages(tracks, edges);
  const progressByTrack = new Map(
    progress?.tracks.map((trackProgress) => [trackProgress.trackKey, trackProgress]) ?? [],
  );
  const nextTopic =
    progress === undefined ? undefined : findNextTopic(visibleStages, progressByTrack);
  const stageByTrack = new Map(
    visibleStages.flatMap((stage, stageIndex) =>
      stage.tracks.map((track) => [track.key, stageIndex] as const),
    ),
  );
  const canDrawCompleteGraph =
    visibleStages.every((stage) => stage.tracks.length <= 2) &&
    edges.every((edge) => {
      const fromStage = stageByTrack.get(edge.fromTrackKey);
      const toStage = stageByTrack.get(edge.toTrackKey);
      return fromStage !== undefined && toStage === fromStage + 1;
    });
  const predecessors = new Map<string, string[]>();
  const trackPosition = new Map(tracks.map((track, index) => [track.title, index]));
  for (const edge of edges) {
    const names = predecessors.get(edge.toTrackKey) ?? [];
    const predecessor = tracks.find((track) => track.key === edge.fromTrackKey);
    if (predecessor !== undefined) {
      names.push(predecessor.title);
      predecessors.set(edge.toTrackKey, names);
    }
  }
  for (const names of predecessors.values()) {
    names.sort(
      (left, right) =>
        (trackPosition.get(left) ?? Number.MAX_SAFE_INTEGER) -
        (trackPosition.get(right) ?? Number.MAX_SAFE_INTEGER),
    );
  }

  return (
    <>
      <SiteHeader />
      <main id="top">
        <section className="hero preparation-hero" aria-labelledby="page-title">
          <p className="article-kicker">Preparation</p>
          <PageHeading id="page-title">Your roadmap</PageHeading>
          <RoadmapProgress
            id="overall-progress"
            title="Overall progress"
            progress={progress}
            pending={progressPending}
            error={progressError}
            retry={retryProgress}
          />
          {nextTopic !== undefined ? (
            <Link
              className="continue-learning"
              to={`/learn/${nextTopic.track.key}/topics/${nextTopic.topic.key}`}
            >
              <span className="continue-learning-kicker">Continue learning</span>
              <strong>{nextTopic.topic.title}</strong>
              <span className="continue-learning-track">{nextTopic.track.title}</span>
              <span className="continue-learning-action" aria-hidden="true">
                Open topic →
              </span>
            </Link>
          ) : progress !== undefined && progress.totalTopics > 0 ? (
            <p className="roadmap-complete-message">All available topics are complete.</p>
          ) : null}
        </section>

        <nav className="preparation-path" aria-label="Your preparation path">
          <h2 className="visually-hidden">Your preparation path</h2>
          <RoadmapTerminal label="Start" connectedTracks={startTrackKeys} tracks={tracks} />
          <ol className="preparation-path-stages">
            {visibleStages.map((stage, stageIndex) => (
              <Fragment key={stage.tracks.map(({ key }) => key).join('-')}>
                {stageIndex > 0 ? (
                  <PathTransition
                    previousTracks={visibleStages[stageIndex - 1]?.tracks ?? []}
                    nextTracks={stage.tracks}
                    edges={edges}
                    drawEdges={canDrawCompleteGraph}
                  />
                ) : null}
                <li className="preparation-path-stage">
                  {stage.tracks.length > 1 ? (
                    <div className="parallel-track-group">
                      <p>{stage.position === 0 ? 'Available tracks' : 'Parallel preparation'}</p>
                      <ul>
                        {stage.tracks.map((track) => (
                          <li key={track.key}>
                            <TrackCard
                              track={track}
                              predecessors={predecessors.get(track.key) ?? []}
                              progress={progressByTrack.get(track.key)}
                            />
                          </li>
                        ))}
                      </ul>
                    </div>
                  ) : (
                    stage.tracks.map((track) => (
                      <TrackCard
                        key={track.key}
                        track={track}
                        predecessors={predecessors.get(track.key) ?? []}
                        progress={progressByTrack.get(track.key)}
                      />
                    ))
                  )}
                </li>
              </Fragment>
            ))}
          </ol>
          <RoadmapTerminal label="End" connectedTracks={endTrackKeys} tracks={tracks} />
        </nav>
      </main>
      <RoadmapFooter />
    </>
  );
}

function RoadmapTerminal({
  label,
  connectedTracks,
  tracks,
}: {
  readonly label: 'Start' | 'End';
  readonly connectedTracks: readonly string[];
  readonly tracks: readonly TrackSummary[];
}) {
  const trackTitles = connectedTracks.flatMap((key) => {
    const track = tracks.find((candidate) => candidate.key === key);
    return track === undefined ? [] : [track.title];
  });
  return (
    <div className={`preparation-terminal preparation-terminal-${label.toLowerCase()}`}>
      <span>{label}</span>
      <span className="visually-hidden">
        {label === 'Start' ? 'Leads to' : 'Reached from'} {trackTitles.join(', ')}
      </span>
    </div>
  );
}

function PathTransition({
  previousTracks,
  nextTracks,
  edges,
  drawEdges,
}: {
  readonly previousTracks: readonly TrackSummary[];
  readonly nextTracks: readonly TrackSummary[];
  readonly edges: readonly RoadmapEdge[];
  readonly drawEdges: boolean;
}) {
  const previousKeys = new Set(previousTracks.map((track) => track.key));
  const nextKeys = new Set(nextTracks.map((track) => track.key));
  const adjacentEdges = drawEdges
    ? edges.filter((edge) => previousKeys.has(edge.fromTrackKey) && nextKeys.has(edge.toTrackKey))
    : [];
  const xPosition = (index: number, count: number) => (count === 1 ? 50 : 25 + index * 50);

  return (
    <li className="path-transition" aria-hidden="true">
      {adjacentEdges.length > 0 ? (
        <svg className="path-transition-graph" viewBox="0 0 100 64" preserveAspectRatio="none">
          {adjacentEdges.map((edge) => {
            const fromIndex = previousTracks.findIndex((track) => track.key === edge.fromTrackKey);
            const toIndex = nextTracks.findIndex((track) => track.key === edge.toTrackKey);
            const fromX = xPosition(fromIndex, previousTracks.length);
            const toX = xPosition(toIndex, nextTracks.length);
            return (
              <g key={`${edge.fromTrackKey}-${edge.toTrackKey}`}>
                <path
                  className="path-transition-line"
                  data-edge={`${edge.fromTrackKey}->${edge.toTrackKey}`}
                  d={`M ${String(fromX)} 0 C ${String(fromX)} 24, ${String(toX)} 40, ${String(toX)} 60`}
                />
                <path
                  className="path-transition-arrow"
                  d={`M ${String(toX - 1.1)} 56 L ${String(toX)} 62 L ${String(toX + 1.1)} 56`}
                />
              </g>
            );
          })}
        </svg>
      ) : null}
    </li>
  );
}

function TrackCard({
  track,
  predecessors,
  progress,
}: {
  readonly track: TrackSummary;
  readonly predecessors: readonly string[];
  readonly progress: TrackProgressSummary | undefined;
}) {
  const counts = countMaterials(track.topics);
  const status = [
    counts.active > 0
      ? `${String(counts.active)} ${counts.active === 1 ? 'topic' : 'topics'}`
      : null,
    counts.comingSoon > 0 ? `${String(counts.comingSoon)} coming soon` : null,
  ]
    .filter((value) => value !== null)
    .join(' · ');

  return (
    <Link className="track-card" to={`/roadmap/${track.key}`}>
      <span className="track-card-title">{track.title}</span>
      <span className="track-card-description">
        {trackDescriptions[track.key] ?? 'Open this preparation track.'}
      </span>
      {predecessors.length > 0 ? (
        <span className="track-card-dependencies">After {predecessors.join(' and ')}</span>
      ) : null}
      {progress !== undefined && progress.totalTopics > 0 ? (
        <span className="track-card-progress">
          <span>
            <span>{trackProgressLabel(progress)}</span>
            <span>{calculateProgressPercent(progress.completedTopics, progress.totalTopics)}%</span>
          </span>
          <progress
            aria-label={`${track.title} progress`}
            value={progress.completedTopics}
            max={progress.totalTopics}
          />
        </span>
      ) : null}
      <span className="track-card-status">{status || 'No topics yet'}</span>
      <span className="track-card-action" aria-hidden="true">
        Open track →
      </span>
    </Link>
  );
}

function trackProgressLabel(progress: TrackProgressSummary): string {
  if (progress.completedTopics === progress.totalTopics) return 'Completed';
  if (
    progress.completedTopics > 0 ||
    progress.topics.some(({ state }) => state === 'IN_PROGRESS')
  ) {
    return 'In progress';
  }
  return 'Not started';
}

function findNextTopic(
  stages: readonly { readonly tracks: readonly TrackSummary[] }[],
  progressByTrack: ReadonlyMap<string, TrackProgressSummary>,
): { readonly track: TrackSummary; readonly topic: TopicSummary } | undefined {
  const candidates = stages.flatMap(({ tracks }) =>
    tracks.flatMap((track) => {
      const states = new Map(
        progressByTrack.get(track.key)?.topics.map((topic) => [topic.topicKey, topic.state]) ?? [],
      );
      return activeMaterialTopics(track.topics).flatMap((topic) => {
        const state = states.get(topic.key) ?? 'NOT_STARTED';
        return state === 'COMPLETED' ? [] : [{ track, topic, state }];
      });
    }),
  );
  const next =
    candidates.find(({ state }) => state === 'IN_PROGRESS') ??
    candidates.find(({ state }) => state === 'NOT_STARTED');
  return next === undefined ? undefined : { track: next.track, topic: next.topic };
}

function activeMaterialTopics(topics: readonly TopicSummary[]): TopicSummary[] {
  return topics.flatMap((topic) => {
    if (topic.kind === 'MATERIAL') {
      return topic.availability === 'ACTIVE' ? [topic] : [];
    }
    return activeMaterialTopics(topic.children);
  });
}

function countMaterials(topics: readonly TopicSummary[]): { active: number; comingSoon: number } {
  return topics.reduce(
    (counts, topic) => {
      if (topic.kind === 'MATERIAL') {
        return {
          active: counts.active + (topic.availability === 'ACTIVE' ? 1 : 0),
          comingSoon: counts.comingSoon + (topic.availability === 'COMING_SOON' ? 1 : 0),
        };
      }
      const childCounts = countMaterials(topic.children);
      return {
        active: counts.active + childCounts.active,
        comingSoon: counts.comingSoon + childCounts.comingSoon,
      };
    },
    { active: 0, comingSoon: 0 },
  );
}

function TrackUnavailable() {
  useDocumentTitle('Track unavailable | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="content-state">
        <PageHeading>Track unavailable</PageHeading>
        <p>This track is not available to your account.</p>
        <Link to="/roadmap">Back to your roadmap</Link>
      </main>
    </>
  );
}

function TrackRoadmap({
  track,
  userId,
  progress,
  progressPending,
  progressError,
  retryProgress,
}: {
  readonly track: TrackSummary;
  readonly userId: string;
  readonly progress: TrackProgressSummary | undefined;
  readonly progressPending: boolean;
  readonly progressError: boolean;
  readonly retryProgress: () => void;
}) {
  useDocumentTitle(`${track.title} | Blueprint`);
  const progressStates =
    progress === undefined
      ? undefined
      : new Map(
          progress.topics.map((topicProgress) => [topicProgress.topicKey, topicProgress.state]),
        );
  const initialOpenSectionKey =
    (progressStates === undefined
      ? undefined
      : track.topics.find(
          (topic) =>
            topic.kind === 'SECTION' &&
            activeMaterialTopics(topic.children).some(
              (material) => progressStates.get(material.key) !== 'COMPLETED',
            ),
        )?.key) ?? track.topics.find((topic) => topic.kind === 'SECTION')?.key;

  return (
    <>
      <SiteHeader />
      <main id="top">
        <section className="hero track-hero" aria-labelledby="page-title">
          <Link className="track-back" to="/roadmap">
            <span aria-hidden="true">←</span> Your roadmap
          </Link>
          <PageHeading id="page-title">{track.title}</PageHeading>
          <RoadmapProgress
            id={`${track.key}-progress`}
            title="Track progress"
            progress={progress}
            pending={progressPending}
            error={progressError}
            retry={retryProgress}
          />
        </section>

        <section className="roadmap" aria-label={`${track.title} roadmap`}>
          <section className="roadmap-group" id={track.key} tabIndex={-1} aria-label={track.title}>
            {track.topics.length === 0 ? (
              <ul className="timeline-list topic-list">
                <li className="timeline-item upcoming-item">
                  <span className="timeline-placeholder" aria-hidden="true" />
                  <span className="upcoming-copy">
                    <span className="item-title">No topics yet</span>
                  </span>
                </li>
              </ul>
            ) : (
              <TopicTree
                trackKey={track.key}
                topics={track.topics}
                userId={userId}
                progressStates={progressStates}
                initialOpenSectionKey={initialOpenSectionKey}
              />
            )}
          </section>
        </section>
      </main>
      <RoadmapFooter />
    </>
  );
}

function RoadmapProgress({
  id,
  title,
  progress,
  pending,
  error,
  retry,
}: {
  readonly id: string;
  readonly title: string;
  readonly progress: { readonly completedTopics: number; readonly totalTopics: number } | undefined;
  readonly pending: boolean;
  readonly error: boolean;
  readonly retry: () => void;
}) {
  const titleId = `${id}-title`;
  const containerRef = useRef<HTMLElement>(null);
  const focusAfterRetryRef = useRef(false);

  useEffect(() => {
    if (focusAfterRetryRef.current && !pending) {
      containerRef.current?.focus();
      focusAfterRetryRef.current = false;
    }
  }, [error, pending, progress]);

  const retryAndRestoreFocus = () => {
    focusAfterRetryRef.current = true;
    retry();
  };

  if (pending) {
    return (
      <section
        ref={containerRef}
        className="roadmap-progress"
        aria-labelledby={titleId}
        aria-busy="true"
        tabIndex={-1}
      >
        <h2 id={titleId}>{title}</h2>
        <p className="roadmap-progress-status">Loading progress…</p>
      </section>
    );
  }
  if (error || progress === undefined) {
    return (
      <section
        ref={containerRef}
        className="roadmap-progress"
        aria-labelledby={titleId}
        role="alert"
        tabIndex={-1}
      >
        <h2 id={titleId}>{title}</h2>
        <p className="roadmap-progress-status">Progress unavailable.</p>
        <button type="button" onClick={retryAndRestoreFocus}>
          Try again
        </button>
      </section>
    );
  }
  if (progress.totalTopics === 0) {
    return (
      <section
        ref={containerRef}
        className="roadmap-progress"
        aria-labelledby={titleId}
        tabIndex={-1}
      >
        <h2 id={titleId}>{title}</h2>
        <p className="roadmap-progress-status">No topics available yet.</p>
      </section>
    );
  }

  const percent = calculateProgressPercent(progress.completedTopics, progress.totalTopics);
  const topicLabel = progress.totalTopics === 1 ? 'topic' : 'topics';
  return (
    <section
      ref={containerRef}
      className="roadmap-progress"
      aria-labelledby={titleId}
      tabIndex={-1}
    >
      <div className="roadmap-progress-heading">
        <h2 id={titleId}>{title}</h2>
        <strong>{percent}%</strong>
      </div>
      <progress
        aria-labelledby={titleId}
        value={progress.completedTopics}
        max={progress.totalTopics}
      />
      <p className="roadmap-progress-status">
        {progress.completedTopics} of {progress.totalTopics} {topicLabel} completed
      </p>
    </section>
  );
}

function RoadmapFooter() {
  return (
    <footer>
      <p>A project by Coder Doesn't Know.</p>
    </footer>
  );
}

function TopicTree({
  trackKey,
  topics,
  userId,
  progressStates,
  initialOpenSectionKey,
  nested = false,
  depth = 0,
}: {
  readonly trackKey: string;
  readonly topics: readonly TopicSummary[];
  readonly userId: string;
  readonly progressStates: ReadonlyMap<string, TopicProgressState> | undefined;
  readonly initialOpenSectionKey: string | undefined;
  readonly nested?: boolean;
  readonly depth?: number;
}) {
  return (
    <ul className={nested ? 'topic-children' : 'timeline-list topic-list'}>
      {topics.map((topic) => {
        if (topic.kind === 'SECTION') {
          return (
            <CollapsibleTopicSection
              key={topic.key}
              trackKey={trackKey}
              topic={topic}
              userId={userId}
              progressStates={progressStates}
              initialOpen={depth > 0 || topic.key === initialOpenSectionKey}
              initialOpenSectionKey={initialOpenSectionKey}
              depth={depth}
            />
          );
        }

        if (topic.availability === 'COMING_SOON') {
          return (
            <li className="timeline-item upcoming-item" key={topic.key}>
              <span className="timeline-placeholder" aria-hidden="true" />
              <span className="upcoming-copy">
                <span className="item-title">{topic.title}</span>
                <small className="item-description">{topic.summary}</small>
                <span className="topic-availability">Coming soon</span>
              </span>
            </li>
          );
        }

        const hasReader = trackKey === 'algorithms' && hasTopicReader(topic.key);
        return hasReader ? (
          <RoadmapMaterial key={topic.key} trackKey={trackKey} topic={topic} userId={userId} />
        ) : (
          <li className="timeline-item upcoming-item" key={topic.key}>
            <span className="timeline-placeholder" aria-hidden="true" />
            <span className="upcoming-copy">
              <span className="item-title">{topic.title}</span>
              <small className="item-description">{topic.summary} · Reader coming soon</small>
            </span>
          </li>
        );
      })}
    </ul>
  );
}

function CollapsibleTopicSection({
  trackKey,
  topic,
  userId,
  progressStates,
  initialOpen,
  initialOpenSectionKey,
  depth,
}: {
  readonly trackKey: string;
  readonly topic: TopicSummary;
  readonly userId: string;
  readonly progressStates: ReadonlyMap<string, TopicProgressState> | undefined;
  readonly initialOpen: boolean;
  readonly initialOpenSectionKey: string | undefined;
  readonly depth: number;
}) {
  const [open, setOpen] = useState(initialOpen);
  const userToggledRef = useRef(false);
  const detailsRef = useRef<HTMLDetailsElement>(null);
  const summaryRef = useRef<HTMLElement>(null);

  useEffect(() => {
    const focusedElement = document.activeElement;
    const focusIsInsideSectionContent =
      focusedElement !== null &&
      detailsRef.current?.contains(focusedElement) === true &&
      focusedElement !== summaryRef.current;
    if (!userToggledRef.current && !focusIsInsideSectionContent) setOpen(initialOpen);
  }, [initialOpen]);

  const headingLevel = Math.min(2 + depth, 6);
  const counts = countMaterials(topic.children);
  const completed = activeMaterialTopics(topic.children).filter(
    (material) => progressStates?.get(material.key) === 'COMPLETED',
  ).length;
  const activeLabel = `${String(counts.active)} ${counts.active === 1 ? 'topic' : 'topics'}`;
  const sectionStatus =
    counts.active === 0
      ? 'No active topics'
      : progressStates === undefined
        ? activeLabel
        : `${String(completed)}/${activeLabel} complete`;
  const comingSoonStatus =
    counts.comingSoon > 0 ? ` · ${String(counts.comingSoon)} coming soon` : '';

  return (
    <li className="roadmap-topic-section">
      <details
        ref={detailsRef}
        open={open}
        onToggle={(event) => {
          setOpen(event.currentTarget.open);
        }}
      >
        <summary
          ref={summaryRef}
          className="roadmap-topic-section-heading"
          aria-label={`${topic.title}. ${topic.summary}. ${sectionStatus}${comingSoonStatus}`}
          onClick={() => {
            userToggledRef.current = true;
          }}
          onKeyUp={(event) => {
            if (event.key === 'Enter' || event.key === ' ') userToggledRef.current = true;
          }}
        >
          {createElement(
            `h${String(headingLevel)}`,
            { className: 'roadmap-topic-section-heading-content', 'aria-label': topic.title },
            <Fragment>
              <span className="roadmap-topic-section-title">
                <span
                  className={`roadmap-topic-section-title-text${depth > 0 ? ' is-nested' : ''}`}
                >
                  {topic.title}
                </span>
                <span className="roadmap-topic-section-toggle" aria-hidden="true">
                  ↓
                </span>
              </span>
              <span className="roadmap-topic-section-description">{topic.summary}</span>
              <span className="roadmap-topic-section-status">
                {sectionStatus}
                {comingSoonStatus}
              </span>
            </Fragment>,
          )}
        </summary>
        <TopicTree
          trackKey={trackKey}
          topics={topic.children}
          userId={userId}
          progressStates={progressStates}
          initialOpenSectionKey={initialOpenSectionKey}
          nested
          depth={depth + 1}
        />
      </details>
    </li>
  );
}

function RoadmapMaterial({
  trackKey,
  topic,
  userId,
}: {
  readonly trackKey: string;
  readonly topic: TopicSummary;
  readonly userId: string;
}) {
  const progress = useTopicProgress({ kind: 'learner', userId }, trackKey, topic.key);
  const completed =
    progress.requiredIds.length > 0 &&
    progress.requiredIds.every((checkpointKey) => progress.completedIds.has(checkpointKey));

  return (
    <ChecklistItem
      id={`topic-${trackKey}-${topic.key}`}
      title={topic.title}
      description={topic.summary}
      path={`/learn/${trackKey}/topics/${topic.key}`}
      checked={completed}
      disabled={progress.isPending || progress.isLoadError}
      statusMessage={progress.isPending ? 'Loading progress…' : undefined}
      errorMessage={
        progress.isError ? `${topic.title} progress could not be loaded or saved.` : undefined
      }
      onErrorRetry={progress.isLoadError ? progress.retry : undefined}
      onCheckedChange={(_id, checked) => {
        progress.setTopicCompleted(checked);
      }}
    />
  );
}
