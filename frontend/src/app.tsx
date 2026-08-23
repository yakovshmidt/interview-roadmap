import { ChecklistItem } from './components/checklist-item';
import { KnowledgeCheck } from './components/knowledge-check';
import { PracticeItem } from './components/practice-item';
import {
  checkpointIds,
  knowledgeChecks,
  learningMaterials,
  practiceProblems,
  upcomingTopics,
} from './content/algorithms';
import { useLocalProgress } from './features/progress/use-local-progress';

export function App() {
  const { completedIds, setCompleted, reset } = useLocalProgress(checkpointIds);
  const completedCount = completedIds.size;
  const progressPercent = Math.round((completedCount / checkpointIds.length) * 100);

  const resetProgress = () => {
    const confirmed = window.confirm('Reset every completed item on this device?');

    if (confirmed) {
      reset();
    }
  };

  return (
    <>
      <header className="site-header">
        <a className="brand" href="#top" aria-label="Interview Roadmap home">
          Interview <span>Roadmap</span>
        </a>
        <a className="header-link" href="#algorithms">
          Algorithms
        </a>
      </header>

      <main id="top">
        <section className="hero" aria-labelledby="page-title">
          <h1 id="page-title">
            Interview <span>Roadmap</span>
          </h1>
          <p className="hero-copy">A focused algorithms interview preparation path</p>

          <div className="progress-summary">
            <span id="path-progress-label" aria-live="polite">
              {progressPercent}% complete
            </span>
            <span aria-hidden="true">•</span>
            <span>
              {completedCount}/{checkpointIds.length} checkpoints done
            </span>
          </div>
          <progress
            className="visually-hidden"
            value={completedCount}
            max={checkpointIds.length}
            aria-label="Path progress"
          >
            {progressPercent}%
          </progress>
          <button
            className="reset-button"
            type="button"
            onClick={resetProgress}
            disabled={completedCount === 0}
          >
            Reset progress
          </button>
        </section>

        <div className="roadmap" id="algorithms">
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

          <section className="roadmap-group" aria-labelledby="practice-title">
            <div className="group-heading">
              <h2 id="practice-title">Arrays &amp; Lists</h2>
              <p>Seven selected problems</p>
            </div>
            <ul className="timeline-list" aria-label="LeetCode practice problems">
              {practiceProblems.map((problem) => (
                <PracticeItem
                  key={problem.id}
                  problem={problem}
                  checked={completedIds.has(problem.id)}
                  onCheckedChange={setCompleted}
                />
              ))}
            </ul>
          </section>

          <section className="roadmap-group" aria-labelledby="knowledge-title">
            <div className="group-heading">
              <h2 id="knowledge-title">Knowledge check</h2>
              <p>Reveal the answer, then mark reviewed</p>
            </div>
            <div className="timeline-list knowledge-list">
              {knowledgeChecks.map((item) => (
                <KnowledgeCheck
                  key={item.id}
                  item={item}
                  checked={completedIds.has(item.id)}
                  onCheckedChange={setCompleted}
                />
              ))}
            </div>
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
        </div>
      </main>

      <footer>
        <p>Local prototype · progress stays in this browser</p>
      </footer>
    </>
  );
}
