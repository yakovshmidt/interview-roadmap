import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';

import { KnowledgeCheck } from '../components/knowledge-check';
import { PracticeItem } from '../components/practice-item';
import { SiteHeader } from '../components/site-header';
import {
  arraysAndListsArticleId,
  arraysAndListsCheckpointIds,
  arraysAndListsExtraResources,
  arraysAndListsKnowledgeChecks,
  arraysAndListsOptionalCheckpointIds,
  arraysAndListsPracticeProblems,
  arraysAndListsRequiredCheckpointIds,
} from '../content/arrays-and-lists';
import arraysAndListsMarkdown from '../content/arrays-and-lists.md?raw';
import arraysAndListsOutroMarkdown from '../content/arrays-and-lists-outro.md?raw';
import { allCheckpointIds } from '../content/algorithms';
import { MarkdownArticle } from '../features/content/markdown-article';
import { CurriculumNavigation } from '../features/curriculum/curriculum-navigation';
import { useDocumentTitle } from '../features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from '../features/progress/progress';
import { useLocalProgress } from '../features/progress/use-local-progress';

const practiceSourceGroups = ['Easy', 'Medium', 'Hard'] as const;

export function ArraysAndListsPage() {
  useDocumentTitle('Arrays & Lists | Interview Roadmap');

  const dialogRef = useRef<HTMLDialogElement>(null);
  const curriculumButtonRef = useRef<HTMLButtonElement>(null);
  const pendingFocusTargetRef = useRef<string | null>(null);
  const [isCurriculumOpen, setCurriculumOpen] = useState(false);
  const { completedIds, setCompleted, clearCompleted } = useLocalProgress(allCheckpointIds);

  const requiredCompletedCount = countCompleted(completedIds, arraysAndListsRequiredCheckpointIds);
  const optionalCompletedCount = countCompleted(completedIds, arraysAndListsOptionalCheckpointIds);
  const topicCompletedCount = countCompleted(completedIds, arraysAndListsCheckpointIds);
  const topicProgressPercent = calculateProgressPercent(
    requiredCompletedCount,
    arraysAndListsRequiredCheckpointIds.length,
  );

  useEffect(() => {
    const dialog = dialogRef.current;

    if (dialog === null) {
      return;
    }

    const closeFromBackdrop = (event: MouseEvent) => {
      if (event.target === dialog) {
        dialog.close();
      }
    };

    dialog.addEventListener('click', closeFromBackdrop);

    return () => {
      dialog.removeEventListener('click', closeFromBackdrop);
      document.body.classList.remove('dialog-open');
    };
  }, []);

  const openCurriculum = () => {
    const dialog = dialogRef.current;

    if (dialog !== null && !dialog.open) {
      pendingFocusTargetRef.current = null;
      dialog.showModal();
      document.body.classList.add('dialog-open');
      setCurriculumOpen(true);
    }
  };

  const closeCurriculum = () => {
    dialogRef.current?.close();
  };

  const navigateFromCurriculum = (targetId?: string) => {
    pendingFocusTargetRef.current = targetId ?? null;
    closeCurriculum();
  };

  const handleCurriculumClose = () => {
    setCurriculumOpen(false);
    document.body.classList.remove('dialog-open');

    const targetId = pendingFocusTargetRef.current;
    pendingFocusTargetRef.current = null;

    if (targetId === null) {
      curriculumButtonRef.current?.focus();
      return;
    }

    window.requestAnimationFrame(() => {
      document.getElementById(targetId)?.focus();
    });
  };

  const resetTopicProgress = () => {
    const confirmed = window.confirm('Reset Arrays & Lists progress on this device?');

    if (confirmed) {
      clearCompleted(arraysAndListsCheckpointIds);
    }
  };

  return (
    <>
      <a className="skip-link" href="#article-content">
        Skip to article
      </a>
      <SiteHeader>
        <button
          ref={curriculumButtonRef}
          className="curriculum-button"
          type="button"
          aria-controls="curriculum-dialog"
          aria-expanded={isCurriculumOpen}
          onClick={openCurriculum}
        >
          Curriculum
        </button>
      </SiteHeader>

      <div className="reader-shell">
        <aside className="reader-sidebar">
          <CurriculumNavigation idPrefix="sidebar" />
        </aside>

        <main className="article-column" id="article-content" tabIndex={-1}>
          <nav className="breadcrumbs" aria-label="Breadcrumb">
            <Link to="/">Algorithms</Link>
            <span aria-hidden="true">/</span>
            <span>Core data structures</span>
          </nav>

          <header className="article-header">
            <p className="article-kicker">Core data structures</p>
            <h1 tabIndex={-1}>Arrays &amp; Lists</h1>
            <p className="article-summary">
              Learn how arrays and linked lists store data, where their operations differ, and how
              to choose between them in an interview.
            </p>

            <section className="topic-progress" aria-labelledby="topic-progress-title">
              <div className="topic-progress-copy">
                <div>
                  <p id="topic-progress-title">Topic progress</p>
                  <p className="topic-progress-status" aria-live="polite">
                    <strong>{topicProgressPercent}% complete</strong>
                    <span aria-hidden="true"> · </span>
                    {requiredCompletedCount}/{arraysAndListsRequiredCheckpointIds.length} required
                    {arraysAndListsOptionalCheckpointIds.length > 0 ? (
                      <>
                        <span aria-hidden="true"> · </span>
                        {optionalCompletedCount}/{arraysAndListsOptionalCheckpointIds.length}{' '}
                        optional
                      </>
                    ) : null}
                  </p>
                </div>
                <button
                  className="reset-button topic-reset"
                  type="button"
                  disabled={topicCompletedCount === 0}
                  onClick={resetTopicProgress}
                >
                  Reset topic
                </button>
              </div>
              <progress
                value={requiredCompletedCount}
                max={arraysAndListsRequiredCheckpointIds.length}
                aria-label="Arrays and Lists topic progress"
              >
                {topicProgressPercent}%
              </progress>
            </section>
          </header>

          <article className="prose">
            <MarkdownArticle
              markdown={arraysAndListsMarkdown}
              tableLabel="Array and linked list operation comparison"
            />
          </article>

          <section className="theory-completion" aria-labelledby="theory-completion-title">
            <label htmlFor={arraysAndListsArticleId}>
              <input
                id={arraysAndListsArticleId}
                type="checkbox"
                checked={completedIds.has(arraysAndListsArticleId)}
                aria-labelledby="theory-completion-title"
                onChange={(event) => {
                  setCompleted(arraysAndListsArticleId, event.target.checked);
                }}
              />
              <span>
                <strong id="theory-completion-title">Theory reviewed</strong>
                <span>Mark after reading the lesson shown above.</span>
              </span>
            </label>
          </section>

          <section className="topic-section" id="practice" aria-labelledby="practice-title">
            <header className="topic-section-heading">
              <p>Practice</p>
              <h2 id="practice-title" tabIndex={-1}>
                Solve the selected problems
              </h2>
              <p>
                Opening LeetCode does not mark a problem complete. Check it only after you have
                solved and reviewed your approach.
              </p>
            </header>

            {practiceSourceGroups.map((sourceGroup) => {
              const groupProblems = arraysAndListsPracticeProblems.filter(
                (problem) => problem.sourceGroup === sourceGroup,
              );

              if (groupProblems.length === 0) {
                return null;
              }

              const groupId = `practice-${sourceGroup.toLowerCase()}`;

              return (
                <section className="practice-group" aria-labelledby={groupId} key={sourceGroup}>
                  <h3 id={groupId}>{sourceGroup}</h3>
                  <ul className="topic-checklist" aria-label={`${sourceGroup} practice problems`}>
                    {groupProblems.map((problem) => (
                      <PracticeItem
                        key={problem.id}
                        problem={problem}
                        checked={completedIds.has(problem.id)}
                        onCheckedChange={setCompleted}
                      />
                    ))}
                  </ul>
                </section>
              );
            })}
          </section>

          <section
            className="topic-section"
            id="knowledge-check"
            aria-labelledby="knowledge-check-title"
          >
            <header className="topic-section-heading">
              <p>Self-check</p>
              <h2 id="knowledge-check-title" tabIndex={-1}>
                Knowledge check
              </h2>
              <p>Think first, reveal the authored answer, then mark the question reviewed.</p>
            </header>
            <div className="topic-knowledge-list">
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

          <article className="prose prose-outro">
            <MarkdownArticle markdown={arraysAndListsOutroMarkdown} />
          </article>

          {arraysAndListsExtraResources.length > 0 ? (
            <section className="topic-section extra-resources" aria-labelledby="resources-title">
              <header className="topic-section-heading">
                <p>Continue learning</p>
                <h2 id="resources-title" tabIndex={-1}>
                  Extra materials
                </h2>
              </header>
              <ul>
                {arraysAndListsExtraResources.map((resource) => (
                  <li key={resource.url}>
                    <a href={resource.url} target="_blank" rel="noreferrer">
                      {resource.title} <span aria-hidden="true">↗</span>
                      <span className="visually-hidden"> (opens in a new tab)</span>
                    </a>
                  </li>
                ))}
              </ul>
            </section>
          ) : null}

          <nav className="article-navigation" aria-label="Lesson navigation">
            <Link to="/">
              <span aria-hidden="true">←</span>
              <span>
                <small>Back to</small>
                Algorithms roadmap
              </span>
            </Link>
            <span className="next-topic">
              <small>Next topic</small>
              Stack and Queue · coming soon
            </span>
          </nav>
        </main>
      </div>

      <dialog
        className="curriculum-dialog"
        id="curriculum-dialog"
        ref={dialogRef}
        aria-labelledby="curriculum-dialog-title"
        onClose={handleCurriculumClose}
      >
        <div className="curriculum-dialog-header">
          <h2 id="curriculum-dialog-title">Algorithms curriculum</h2>
          <form method="dialog">
            <button type="submit" aria-label="Close curriculum">
              Close
            </button>
          </form>
        </div>
        <CurriculumNavigation idPrefix="dialog" onNavigate={navigateFromCurriculum} />
      </dialog>
    </>
  );
}
