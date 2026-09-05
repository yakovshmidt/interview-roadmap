import { useEffect, useRef, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Navigate } from 'react-router';

import { ChecklistItem } from './components/checklist-item';
import { SiteHeader } from './components/site-header';
import { hasTopicReader } from './content/algorithms';
import { useAuthSession } from './features/auth/auth-session';
import { LearnerTracksApiError, useLearnerTracks } from './features/catalog/learner-tracks';
import { type TrackSummary } from './features/catalog/public-tracks';
import { useDocumentTitle } from './features/navigation/use-document-title';
import {
  arraysAndListsArticleId,
  getTopicCompletionCheckpointId,
} from './features/progress/topic-checkpoints';
import { useLocalProgress } from './features/progress/use-local-progress';

export function App() {
  useDocumentTitle('My Roadmap | Blueprint');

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
    return (
      <Navigate
        replace
        to={sessionQuery.data.status === 'PENDING' ? '/pending' : '/access-unavailable'}
      />
    );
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

  return <GrantedRoadmap tracks={tracksQuery.data} />;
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

function GrantedRoadmap({ tracks }: { readonly tracks: readonly TrackSummary[] }) {
  const { completedIds, setCompleted } = useLocalProgress();

  return (
    <>
      <SiteHeader />
      <main id="top">
        <section className="hero" aria-labelledby="page-title">
          <PageHeading id="page-title">
            Interview <span>Roadmap</span>
          </PageHeading>
          <p className="hero-copy">Your granted interview preparation tracks</p>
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
                <p>Topics included in your access</p>
              </div>
              <ul className="timeline-list topic-list">
                {track.topics.map((topic) => {
                  const hasReader = track.key === 'algorithms' && hasTopicReader(topic.key);
                  const checkpointId = hasReader
                    ? getAlgorithmTopicCompletionId(topic.key)
                    : `topic-${track.key}-${topic.key}`;

                  return hasReader ? (
                    <ChecklistItem
                      key={topic.key}
                      id={checkpointId}
                      title={topic.title}
                      description={topic.summary}
                      path={`/learn/${track.key}/topics/${topic.key}`}
                      checked={completedIds.has(checkpointId)}
                      onCheckedChange={setCompleted}
                    />
                  ) : (
                    <li className="timeline-item upcoming-item" key={topic.key}>
                      <span className="timeline-placeholder" aria-hidden="true" />
                      <span className="upcoming-copy">
                        <span className="item-title">{topic.title}</span>
                        <small className="item-description">
                          {topic.summary} · Reader coming soon
                        </small>
                      </span>
                    </li>
                  );
                })}
                {track.topics.length === 0 ? (
                  <li className="timeline-item upcoming-item">
                    <span className="timeline-placeholder" aria-hidden="true" />
                    <span className="upcoming-copy">
                      <span className="item-title">No topics released yet</span>
                      <small className="item-description">
                        Topics will appear here when they become available.
                      </small>
                    </span>
                  </li>
                ) : null}
              </ul>
            </section>
          ))}
        </section>
      </main>
      <footer>
        <p>Local prototype · progress stays in this browser</p>
      </footer>
    </>
  );
}

function getAlgorithmTopicCompletionId(topicKey: string): string {
  return getTopicCompletionCheckpointId(
    topicKey === 'arrays-and-lists' ? arraysAndListsArticleId : `material-${topicKey}`,
  );
}
