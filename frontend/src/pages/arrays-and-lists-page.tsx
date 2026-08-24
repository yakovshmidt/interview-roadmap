import { Link } from 'react-router';

import { KnowledgeCheck } from '../components/knowledge-check';
import { PracticeItem } from '../components/practice-item';
import { SiteHeader } from '../components/site-header';
import {
  arraysAndListsArticleId,
  arraysAndListsCheckpointIds,
  arraysAndListsKnowledgeChecks,
  arraysAndListsOptionalCheckpointIds,
  arraysAndListsPracticeProblems,
  arraysAndListsRequiredCheckpointIds,
} from '../content/arrays-and-lists';
import { allCheckpointIds } from '../content/algorithms';
import { useDocumentTitle } from '../features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from '../features/progress/progress';
import { useLocalProgress } from '../features/progress/use-local-progress';

export function ArraysAndListsPage() {
  useDocumentTitle('Arrays & Lists | Interview Roadmap');

  const { completedIds, setCompleted, clearCompleted } = useLocalProgress(allCheckpointIds);
  const requiredCompletedCount = countCompleted(completedIds, arraysAndListsRequiredCheckpointIds);
  const optionalCompletedCount = countCompleted(completedIds, arraysAndListsOptionalCheckpointIds);
  const topicCompletedCount = countCompleted(completedIds, arraysAndListsCheckpointIds);
  const topicProgressPercent = calculateProgressPercent(
    requiredCompletedCount,
    arraysAndListsRequiredCheckpointIds.length,
  );

  const resetTopicProgress = () => {
    const confirmed = window.confirm('Reset Arrays & Lists progress on this device?');

    if (confirmed) {
      clearCompleted(arraysAndListsCheckpointIds);
    }
  };

  return (
    <>
      <SiteHeader />
      <main className="topic-page">
        <section className="hero topic-hero" aria-labelledby="topic-title">
          <p className="topic-eyebrow">Core data structures</p>
          <h1 id="topic-title" tabIndex={-1}>
            Arrays &amp; Lists
          </h1>
          <p className="hero-copy">
            Compare the access, insertion, deletion, and memory trade-offs behind two core interview
            data structures.
          </p>
          <div className="progress-summary" aria-live="polite">
            <strong>{topicProgressPercent}% complete</strong>
            <span aria-hidden="true">•</span>
            <span>
              {requiredCompletedCount}/{arraysAndListsRequiredCheckpointIds.length} required
            </span>
            {arraysAndListsOptionalCheckpointIds.length > 0 ? (
              <span>
                {optionalCompletedCount}/{arraysAndListsOptionalCheckpointIds.length} optional
              </span>
            ) : null}
          </div>
          <progress
            className="topic-progress-bar"
            value={requiredCompletedCount}
            max={arraysAndListsRequiredCheckpointIds.length}
            aria-label="Arrays and Lists topic progress"
          >
            {topicProgressPercent}%
          </progress>
          <button
            className="reset-button"
            type="button"
            disabled={topicCompletedCount === 0}
            onClick={resetTopicProgress}
          >
            Reset topic
          </button>
        </section>

        <div className="roadmap">
          <section className="roadmap-group is-primary" aria-labelledby="theory-title">
            <div className="group-heading">
              <h2 id="theory-title">Theory</h2>
              <p>Brief introduction</p>
            </div>
            <div className="topic-summary">
              <p>
                Arrays provide constant-time indexed access. Linked lists require traversal, but can
                modify known positions without shifting surrounding elements.
              </p>
              <label className="topic-theory-toggle" htmlFor={arraysAndListsArticleId}>
                <input
                  id={arraysAndListsArticleId}
                  type="checkbox"
                  checked={completedIds.has(arraysAndListsArticleId)}
                  aria-label="Theory reviewed"
                  onChange={(event) => {
                    setCompleted(arraysAndListsArticleId, event.target.checked);
                  }}
                />
                <span>
                  <strong>Theory reviewed</strong>
                  <small>Mark after reading the lesson shown above.</small>
                </span>
              </label>
            </div>
          </section>

          <section className="roadmap-group" aria-labelledby="practice-title">
            <div className="group-heading">
              <h2 id="practice-title">Practice</h2>
              <p>Seven selected Notion tasks</p>
            </div>
            <ul className="timeline-list" aria-label="LeetCode practice problems">
              {arraysAndListsPracticeProblems.map((problem) => (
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
              {arraysAndListsKnowledgeChecks.map((item) => (
                <KnowledgeCheck
                  key={item.id}
                  item={item}
                  checked={completedIds.has(item.id)}
                  onCheckedChange={setCompleted}
                />
              ))}
            </div>
          </section>

          <nav className="topic-back" aria-label="Topic navigation">
            <Link to="/">
              <span aria-hidden="true">←</span> Back to Algorithms roadmap
            </Link>
          </nav>
        </div>
      </main>
    </>
  );
}
