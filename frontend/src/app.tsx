import { ChecklistItem } from './components/checklist-item';
import { SiteHeader } from './components/site-header';
import { foundationCheckpointIds, learningMaterials, upcomingTopics } from './content/algorithms';
import {
  type TopicContentPreview,
  useArraysAndListsContent,
} from './features/content/topic-content-preview';
import { useDocumentTitle } from './features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from './features/progress/progress';
import { getTopicCheckpointSets } from './features/progress/topic-checkpoints';
import { useLocalProgress } from './features/progress/use-local-progress';

export function App() {
  useDocumentTitle('Interview Roadmap');

  const contentQuery = useArraysAndListsContent();

  if (contentQuery.isPending) {
    return (
      <main className="content-state" aria-busy="true">
        Loading roadmap…
      </main>
    );
  }

  if (contentQuery.isError) {
    return (
      <main className="content-state" role="alert">
        <h1>Roadmap unavailable</h1>
        <p>Start the local backend with the local profile, then try again.</p>
        <button type="button" onClick={() => void contentQuery.refetch()}>
          Try again
        </button>
      </main>
    );
  }

  return <Roadmap content={contentQuery.data} />;
}

function Roadmap({ content }: { readonly content: TopicContentPreview }) {
  const topicCheckpoints = getTopicCheckpointSets(content);
  const roadmapCheckpointIds = [...foundationCheckpointIds, ...topicCheckpoints.required];
  const allCheckpointIds = [...foundationCheckpointIds, ...topicCheckpoints.all];

  const { completedIds, setCompleted, clearCompleted } = useLocalProgress();
  const completedCount = countCompleted(completedIds, roadmapCheckpointIds);
  const allCompletedCount = countCompleted(completedIds, allCheckpointIds);
  const progressPercent = calculateProgressPercent(completedCount, roadmapCheckpointIds.length);
  const isArraysAndListsComplete = topicCheckpoints.required.every((checkpointId) =>
    completedIds.has(checkpointId),
  );

  const resetProgress = () => {
    const confirmed = window.confirm('Reset every completed item on this device?');

    if (confirmed) {
      clearCompleted(allCheckpointIds);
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
          <p className="hero-copy">A focused algorithms interview preparation path</p>

          <div className="progress-summary">
            <span id="path-progress-label" aria-live="polite">
              {progressPercent}% complete
            </span>
            <span aria-hidden="true">•</span>
            <span>
              {completedCount}/{roadmapCheckpointIds.length} checkpoints done
            </span>
          </div>
          <progress
            className="visually-hidden"
            value={completedCount}
            max={roadmapCheckpointIds.length}
            aria-label="Path progress"
          >
            {progressPercent}%
          </progress>
          <button
            className="reset-button"
            type="button"
            onClick={resetProgress}
            disabled={allCompletedCount === 0}
          >
            Reset progress
          </button>
        </section>

        <section className="roadmap" id="algorithms" aria-label="Algorithms roadmap" tabIndex={-1}>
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
                  checked={
                    material.path === undefined
                      ? completedIds.has(material.id)
                      : isArraysAndListsComplete
                  }
                  onCheckedChange={setCompleted}
                />
              ))}
            </ul>
          </section>

          <section className="roadmap-group upcoming" aria-labelledby="upcoming-title">
            <div className="group-heading">
              <h2 id="upcoming-title">Coming next</h2>
              <p>One topic per reviewable change</p>
            </div>
            <ul className="timeline-list topic-list">
              {upcomingTopics.map((topic) => (
                <li className="timeline-item upcoming-item" key={topic}>
                  <span className="timeline-placeholder" aria-hidden="true" />
                  <span>{topic}</span>
                </li>
              ))}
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
