import { createElement, useEffect, useRef, type ReactNode } from 'react';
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
  ProgressSummaryApiError,
  type TrackProgressSummary,
  useProgressSummary,
} from './features/progress/use-progress-summary';
import { calculateProgressPercent } from './features/progress/progress';

export function App() {
  const sessionQuery = useAuthSession();
  const { trackKey } = useParams<{ readonly trackKey: string }>();

  if (sessionQuery.isPending) {
    return <RoadmapLoading copy="Checking access…" />;
  }
  if (sessionQuery.isError) {
    return (
      <RoadmapError
        copy="The server could not check your session."
        retry={() => void sessionQuery.refetch()}
      />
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
      (progressQuery.error.status === 401 || progressQuery.error.status === 403));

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
      <RoadmapError
        copy="Your granted tracks could not be loaded."
        retry={() => void tracksQuery.refetch()}
      />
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
    return (
      <PreparationOverview
        tracks={tracksQuery.data}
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
      <PageHeading>Roadmap unavailable</PageHeading>
      <p>{copy}</p>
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
        <PageHeading>Your roadmap is being prepared</PageHeading>
        <p>An administrator has not granted a preparation track yet.</p>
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

const preparationPathStages = [['algorithms'], ['system-design'], ['behavioral', 'cv']] as const;

const trackDescriptions: Readonly<Record<string, string>> = {
  algorithms: 'Build the problem-solving foundation for coding interviews.',
  'system-design': 'Learn to reason about scalable, reliable software systems.',
  behavioral: 'Prepare clear direct answers and evidence-based professional stories.',
  cv: 'Create a focused CV that communicates your experience and impact.',
};

function PreparationOverview({
  tracks,
  progress,
  progressPending,
  progressError,
  retryProgress,
}: {
  readonly tracks: readonly TrackSummary[];
  readonly progress: { readonly completedTopics: number; readonly totalTopics: number } | undefined;
  readonly progressPending: boolean;
  readonly progressError: boolean;
  readonly retryProgress: () => void;
}) {
  useDocumentTitle('Preparation Track | Blueprint');

  const trackByKey = new Map(tracks.map((track) => [track.key, track]));
  const mappedKeys = new Set<string>(preparationPathStages.flat());
  const visibleStages = preparationPathStages
    .map((keys, position) => ({
      position,
      tracks: keys.flatMap((key) => {
        const track = trackByKey.get(key);
        return track === undefined ? [] : [track];
      }),
    }))
    .filter((stage) => stage.tracks.length > 0);
  const additionalTracks = tracks.filter((track) => !mappedKeys.has(track.key));

  return (
    <>
      <SiteHeader />
      <main id="top">
        <section className="hero preparation-hero" aria-labelledby="page-title">
          <p className="article-kicker">Preparation Track</p>
          <PageHeading id="page-title">Your roadmap</PageHeading>
          <p className="hero-copy">Follow the recommended sequence across the tracks.</p>
          <RoadmapProgress
            id="overall-progress"
            title="Overall progress"
            progress={progress}
            pending={progressPending}
            error={progressError}
            retry={retryProgress}
          />
        </section>

        <nav className="preparation-path" aria-labelledby="preparation-path-title">
          <h2 id="preparation-path-title">Preparation stages</h2>
          <ol className="preparation-path-stages">
            {visibleStages.map((stage, stageIndex) => (
              <li
                className="preparation-path-stage"
                key={stage.tracks.map(({ key }) => key).join('-')}
              >
                {stageIndex > 0 &&
                visibleStages[stageIndex - 1]?.position === stage.position - 1 ? (
                  <span className="path-connector" aria-hidden="true">
                    ↓
                  </span>
                ) : null}
                {stage.tracks.length > 1 ? (
                  <div className="parallel-track-group">
                    <p>Prepare in parallel</p>
                    <ul>
                      {stage.tracks.map((track) => (
                        <li key={track.key}>
                          <TrackCard track={track} />
                        </li>
                      ))}
                    </ul>
                  </div>
                ) : (
                  stage.tracks.map((track) => <TrackCard key={track.key} track={track} />)
                )}
              </li>
            ))}
          </ol>

          {additionalTracks.length > 0 ? (
            <section className="additional-tracks" aria-labelledby="additional-tracks-title">
              <h3 id="additional-tracks-title">Additional tracks</h3>
              <ul>
                {additionalTracks.map((track) => (
                  <li key={track.key}>
                    <TrackCard track={track} />
                  </li>
                ))}
              </ul>
            </section>
          ) : null}
        </nav>
      </main>
      <RoadmapFooter />
    </>
  );
}

function TrackCard({ track }: { readonly track: TrackSummary }) {
  const counts = countMaterials(track.topics);
  const status = [
    counts.active > 0 ? `${String(counts.active)} available` : null,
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
      <span className="track-card-status">{status || 'No topics released yet'}</span>
      <span className="track-card-action" aria-hidden="true">
        Open track →
      </span>
    </Link>
  );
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
        <p>This track is not part of your Preparation Track.</p>
        <Link to="/roadmap">Return to Preparation Track</Link>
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

  return (
    <>
      <SiteHeader />
      <main id="top">
        <section className="hero track-hero" aria-labelledby="page-title">
          <Link className="track-back" to="/roadmap">
            <span aria-hidden="true">←</span> Preparation Track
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
                    <span className="item-title">No topics released yet</span>
                    <small className="item-description">
                      Topics will appear here when they become available.
                    </small>
                  </span>
                </li>
              </ul>
            ) : (
              <TopicTree trackKey={track.key} topics={track.topics} userId={userId} />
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
        <p className="roadmap-progress-status">No published topics yet.</p>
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
  nested = false,
  depth = 0,
}: {
  readonly trackKey: string;
  readonly topics: readonly TopicSummary[];
  readonly userId: string;
  readonly nested?: boolean;
  readonly depth?: number;
}) {
  return (
    <ul className={nested ? 'topic-children' : 'timeline-list topic-list'}>
      {topics.map((topic) => {
        if (topic.kind === 'SECTION') {
          const headingLevel = Math.min(2 + depth, 6);
          return (
            <li className="roadmap-topic-section" key={topic.key}>
              <div className="roadmap-topic-section-heading">
                {createElement(`h${String(headingLevel)}`, null, topic.title)}
                <p>{topic.summary}</p>
              </div>
              <TopicTree
                trackKey={trackKey}
                topics={topic.children}
                userId={userId}
                nested
                depth={depth + 1}
              />
            </li>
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
