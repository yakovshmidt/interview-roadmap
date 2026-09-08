import { createElement, useEffect, useRef, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Navigate } from 'react-router';

import { ChecklistItem } from './components/checklist-item';
import { SiteHeader } from './components/site-header';
import { hasTopicReader } from './content/algorithms';
import { useAuthSession } from './features/auth/auth-session';
import { LearnerTracksApiError, useLearnerTracks } from './features/catalog/learner-tracks';
import { type TopicSummary, type TrackSummary } from './features/catalog/public-tracks';
import { useDocumentTitle } from './features/navigation/use-document-title';
import { useTopicProgress } from './features/progress/use-topic-progress';

export function App() {
  useDocumentTitle('Preparation Track | Blueprint');

  const sessionQuery = useAuthSession();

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
    return <LearnerRoadmap userId={sessionQuery.data.userId} />;
  }
  if (sessionQuery.data.authenticated) {
    return <Navigate replace to="/access-unavailable" />;
  }

  return <Navigate replace to="/" />;
}

function LearnerRoadmap({ userId }: { readonly userId: string }) {
  const tracksQuery = useLearnerTracks(userId);
  const queryClient = useQueryClient();
  const authorizationFailed =
    tracksQuery.error instanceof LearnerTracksApiError &&
    (tracksQuery.error.status === 401 || tracksQuery.error.status === 403);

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

  return <GrantedRoadmap tracks={tracksQuery.data} userId={userId} />;
}

function RoadmapLoading({ copy }: { readonly copy: string }) {
  return (
    <main className="content-state" aria-busy="true">
      <PageHeading>{copy}</PageHeading>
    </main>
  );
}

function RoadmapError({ copy, retry }: { readonly copy: string; readonly retry: () => void }) {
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

function GrantedRoadmap({
  tracks,
  userId,
}: {
  readonly tracks: readonly TrackSummary[];
  readonly userId: string;
}) {
  return (
    <>
      <SiteHeader />
      <main id="top">
        <section className="hero" aria-labelledby="page-title">
          <PageHeading id="page-title">
            Interview <span>Roadmap</span>
          </PageHeading>
          <p className="hero-copy">
            Follow your preparation path, complete each topic, and keep moving toward your next
            interview.
          </p>
        </section>

        <section className="roadmap" aria-label="Granted roadmap">
          {tracks.map((track) => (
            <section
              className="roadmap-group"
              id={track.key}
              tabIndex={-1}
              aria-labelledby={`track-${track.key}-title`}
              key={track.key}
            >
              <div className="group-heading">
                <h2 id={`track-${track.key}-title`}>{track.title}</h2>
              </div>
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
          ))}
        </section>
      </main>
      <footer>
        <p>Your progress is saved to your Blueprint account</p>
      </footer>
    </>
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
          const headingLevel = Math.min(3 + depth, 6);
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
