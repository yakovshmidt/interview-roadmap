import { useEffect, useRef, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Link, Navigate } from 'react-router';

import { ChecklistItem } from './components/checklist-item';
import { SiteHeader } from './components/site-header';
import { foundationCheckpointIds, hasTopicReader, learningMaterials } from './content/algorithms';
import { useAuthSession } from './features/auth/auth-session';
import { LearnerTracksApiError, useLearnerTracks } from './features/catalog/learner-tracks';
import { type TrackSummary, usePublicTracks } from './features/catalog/public-tracks';
import { useDocumentTitle } from './features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from './features/progress/progress';
import {
  arraysAndListsArticleId,
  getTopicCompletionCheckpointId,
} from './features/progress/topic-checkpoints';
import { useLocalProgress } from './features/progress/use-local-progress';

export function App() {
  useDocumentTitle('Interview Roadmap');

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

  return <PublicRoadmap />;
}

function PublicRoadmap() {
  const tracksQuery = usePublicTracks();

  if (tracksQuery.isPending) {
    return <RoadmapLoading copy="Loading roadmap…" />;
  }

  if (tracksQuery.isError) {
    return (
      <RoadmapError
        copy="Start the local backend, then try again."
        retry={() => void tracksQuery.refetch()}
      />
    );
  }

  const algorithmsTrack = tracksQuery.data.find((track) => track.key === 'algorithms');
  if (algorithmsTrack === undefined) {
    return (
      <main className="content-state" role="alert">
        <h1>Roadmap unavailable</h1>
        <p>The local catalogue does not include Algorithms.</p>
      </main>
    );
  }

  return <Roadmap track={algorithmsTrack} />;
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

function Roadmap({ track }: { readonly track: TrackSummary }) {
  const roadmapCheckpointIds = foundationCheckpointIds;

  const { completedIds, setCompleted, clearCompleted } = useLocalProgress();
  const completedCount = countCompleted(completedIds, roadmapCheckpointIds);
  const progressPercent = calculateProgressPercent(completedCount, roadmapCheckpointIds.length);
  const topics = [...track.topics]
    .filter(
      (topic) =>
        !learningMaterials.some((material) => material.path === `/algorithms/${topic.key}`),
    )
    .sort((left, right) => left.position - right.position);
  const availableTopicSteps = topics
    .filter((topic) => hasTopicReader(topic.key))
    .map((topic) => ({
      title: topic.title,
      path: `/algorithms/${topic.key}`,
      completionCheckpointId: getAlgorithmTopicCompletionId(topic.key),
    }));
  const nextStep = [
    ...learningMaterials.map((material) => ({
      title: material.title,
      path: material.path,
      completionCheckpointId: material.id,
    })),
    ...availableTopicSteps,
  ].find((step) => !completedIds.has(step.completionCheckpointId));

  const resetProgress = () => {
    const confirmed = window.confirm('Reset Start here progress on this device?');

    if (confirmed) {
      clearCompleted(foundationCheckpointIds);
    }
  };

  return (
    <>
      <SiteHeader />

      <main id="top">
        <section className="hero" aria-labelledby="page-title">
          <PageHeading id="page-title">
            Interview <span>Roadmap</span>
          </PageHeading>
          <p className="hero-copy">
            A focused {track.title.toLowerCase()} interview preparation path
          </p>

          <div className="progress-summary">
            <span id="path-progress-label" aria-live="polite">
              {progressPercent}% complete
            </span>
            <span aria-hidden="true">•</span>
            <span>
              {completedCount}/{roadmapCheckpointIds.length} Start here checkpoints done
            </span>
          </div>
          <progress
            className="visually-hidden"
            value={completedCount}
            max={roadmapCheckpointIds.length}
            aria-label="Start here progress"
          >
            {progressPercent}%
          </progress>
          <button
            className="reset-button"
            type="button"
            onClick={resetProgress}
            disabled={completedCount === 0}
          >
            Reset Start here progress
          </button>
          {nextStep?.path !== undefined ? (
            <p className="continue-learning">
              <span>Continue with</span> <Link to={nextStep.path}>{nextStep.title}</Link>
            </p>
          ) : null}
        </section>

        <section
          className="roadmap"
          id="algorithms"
          aria-label={`${track.title} roadmap`}
          tabIndex={-1}
        >
          <section className="roadmap-group is-primary" aria-labelledby="foundations-title">
            <div className="group-heading">
              <h2 id="foundations-title">Start here</h2>
              <p>Core concepts before practice</p>
            </div>
            <ul className="timeline-list" aria-label="Foundation materials">
              {learningMaterials.map((material) => (
                <ChecklistItem
                  key={material.id}
                  {...material}
                  checked={completedIds.has(material.id)}
                  onCheckedChange={setCompleted}
                />
              ))}
            </ul>
          </section>

          <section className="roadmap-group upcoming" aria-labelledby="topics-title">
            <div className="group-heading">
              <h2 id="topics-title">{track.title}</h2>
              <p>Topics available in the local catalogue</p>
            </div>
            <ul className="timeline-list topic-list">
              {topics.map((topic) =>
                hasTopicReader(topic.key) ? (
                  <ChecklistItem
                    key={topic.key}
                    id={`topic-${topic.key}`}
                    title={topic.title}
                    description={topic.summary}
                    path={`/algorithms/${topic.key}`}
                    checked={completedIds.has(getAlgorithmTopicCompletionId(topic.key))}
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
                ),
              )}
            </ul>
          </section>
        </section>
      </main>

      <footer>
        <p>Local prototype · progress stays in this browser</p>
      </footer>
    </>
  );
}
