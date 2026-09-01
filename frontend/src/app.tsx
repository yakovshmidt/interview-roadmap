import { Link } from 'react-router';

import { ChecklistItem } from './components/checklist-item';
import { SiteHeader } from './components/site-header';
import { foundationCheckpointIds, hasTopicReader, learningMaterials } from './content/algorithms';
import { type PublicTrack, usePublicTracks } from './features/catalog/public-tracks';
import { useDocumentTitle } from './features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from './features/progress/progress';
import {
  arraysAndListsArticleId,
  getTopicCompletionCheckpointId,
} from './features/progress/topic-checkpoints';
import { useLocalProgress } from './features/progress/use-local-progress';

export function App() {
  useDocumentTitle('Interview Roadmap');

  const tracksQuery = usePublicTracks();

  if (tracksQuery.isPending) {
    return (
      <main className="content-state" aria-busy="true">
        Loading roadmap…
      </main>
    );
  }

  if (tracksQuery.isError) {
    return (
      <main className="content-state" role="alert">
        <h1>Roadmap unavailable</h1>
        <p>Start the local backend, then try again.</p>
        <button type="button" onClick={() => void tracksQuery.refetch()}>
          Try again
        </button>
      </main>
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

function Roadmap({ track }: { readonly track: PublicTrack }) {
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
      completionCheckpointId: getTopicCompletionCheckpointId(
        topic.key === 'arrays-and-lists' ? arraysAndListsArticleId : `material-${topic.key}`,
      ),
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
          <h1 id="page-title" tabIndex={-1}>
            Interview <span>Roadmap</span>
          </h1>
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
                    checked={completedIds.has(
                      getTopicCompletionCheckpointId(
                        topic.key === 'arrays-and-lists'
                          ? arraysAndListsArticleId
                          : `material-${topic.key}`,
                      ),
                    )}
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
