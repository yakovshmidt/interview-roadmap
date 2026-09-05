import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';

import { KnowledgeCheck } from '../components/knowledge-check';
import { PracticeItem } from '../components/practice-item';
import { ResourceItem } from '../components/resource-item';
import { SiteHeader } from '../components/site-header';
import { ArticleTableOfContents } from '../features/content/article-table-of-contents';
import { MarkdownArticle } from '../features/content/markdown-article';
import {
  type ArticleHeading,
  createMarkdownHeadingExtractor,
} from '../features/content/markdown-headings';
import {
  type TopicContentAccess,
  TopicContentApiError,
  useTopicContent,
} from '../features/content/topic-content-preview';
import { CurriculumNavigation } from '../features/curriculum/curriculum-navigation';
import { useDocumentTitle } from '../features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from '../features/progress/progress';
import {
  arraysAndListsArticleId,
  getManualTopicCompletionCheckpointId,
  getTopicCompletionCheckpointId,
  getTopicCheckpointSets,
} from '../features/progress/topic-checkpoints';
import { useLocalProgress } from '../features/progress/use-local-progress';

const practiceSourceGroups = ['Easy', 'Medium', 'Hard'] as const;

export function ArraysAndListsPage({
  contentAccess = { kind: 'preview' },
}: {
  readonly contentAccess?: TopicContentAccess;
}) {
  useDocumentTitle('Arrays & Lists | Interview Roadmap');

  const dialogRef = useRef<HTMLDialogElement>(null);
  const curriculumButtonRef = useRef<HTMLButtonElement>(null);
  const pageHeadingRef = useRef<HTMLHeadingElement>(null);
  const stateHeadingRef = useRef<HTMLHeadingElement>(null);
  const [isCurriculumOpen, setCurriculumOpen] = useState(false);
  const contentQuery = useTopicContent(contentAccess, 'algorithms', 'arrays-and-lists');
  const topicCheckpoints =
    contentQuery.data === undefined
      ? { all: [], required: [], optional: [] }
      : getTopicCheckpointSets(contentQuery.data, arraysAndListsArticleId);
  const { completedIds, setCompleted, clearCompleted } = useLocalProgress();

  const requiredCompletedCount = countCompleted(completedIds, topicCheckpoints.required);
  const optionalCompletedCount = countCompleted(completedIds, topicCheckpoints.optional);
  const topicCompletedCount = countCompleted(completedIds, topicCheckpoints.all);
  const topicProgressPercent = calculateProgressPercent(
    requiredCompletedCount,
    topicCheckpoints.required.length,
  );
  const topicCompletionCheckpointId = getTopicCompletionCheckpointId(arraysAndListsArticleId);
  const manualTopicCompletionCheckpointId =
    getManualTopicCompletionCheckpointId(arraysAndListsArticleId);
  const hasManualTopicCompletion = completedIds.has(manualTopicCompletionCheckpointId);
  const hasTopicProgress =
    topicCompletedCount > 0 ||
    completedIds.has(topicCompletionCheckpointId) ||
    hasManualTopicCompletion;
  const isTopicComplete =
    topicCheckpoints.required.length > 0 &&
    requiredCompletedCount === topicCheckpoints.required.length;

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
      dialog.showModal();
      document.body.classList.add('dialog-open');
      setCurriculumOpen(true);
    }
  };

  const handleCurriculumClose = () => {
    setCurriculumOpen(false);
    document.body.classList.remove('dialog-open');
    curriculumButtonRef.current?.focus();
  };

  const resetTopicProgress = () => {
    const confirmed = window.confirm('Reset Arrays & Lists progress on this device?');

    if (confirmed) {
      clearCompleted([
        ...topicCheckpoints.all,
        topicCompletionCheckpointId,
        manualTopicCompletionCheckpointId,
      ]);
    }
  };

  useEffect(() => {
    if (contentQuery.data !== undefined) {
      window.requestAnimationFrame(() => {
        pageHeadingRef.current?.focus();
      });
    }
  }, [contentQuery.data]);

  useEffect(() => {
    if (contentQuery.isError) {
      window.requestAnimationFrame(() => stateHeadingRef.current?.focus());
    }
  }, [contentQuery.isError]);

  useEffect(() => {
    if (contentQuery.data !== undefined && !hasManualTopicCompletion) {
      setCompleted(topicCompletionCheckpointId, isTopicComplete);
    }
  }, [
    contentQuery.data,
    hasManualTopicCompletion,
    isTopicComplete,
    manualTopicCompletionCheckpointId,
    setCompleted,
    topicCompletionCheckpointId,
  ]);

  if (contentQuery.isPending) {
    return (
      <main className="content-state" aria-busy="true">
        <h1 ref={stateHeadingRef} tabIndex={-1}>
          Loading Arrays &amp; Lists
        </h1>
        <p>Loading lesson content…</p>
      </main>
    );
  }

  if (contentQuery.isError) {
    const inaccessible =
      contentAccess.kind === 'learner' &&
      contentQuery.error instanceof TopicContentApiError &&
      contentQuery.error.status === 404;
    return (
      <main className="content-state" role="alert">
        <h1 ref={stateHeadingRef} tabIndex={-1}>
          Arrays &amp; Lists unavailable
        </h1>
        <p>
          {inaccessible
            ? 'This topic is not available in your roadmap.'
            : 'Lesson content could not be loaded. Try again.'}
        </p>
        {inaccessible ? (
          <Link to="/roadmap">Return to your roadmap</Link>
        ) : (
          <button type="button" onClick={() => void contentQuery.refetch()}>
            Try again
          </button>
        )}
      </main>
    );
  }

  const content = contentQuery.data;
  const practiceProblems = content.problems;
  const knowledgeChecks = (content.quiz?.questions ?? []).map((question) => ({
    id: question.id,
    question: question.prompt,
    answer: question.answer,
  }));
  const extractHeadings = createMarkdownHeadingExtractor();
  const articleHeadings = extractHeadings(content.article.markdown);
  const outroHeadings =
    content.outroMarkdown === null ? [] : extractHeadings(content.outroMarkdown);
  const tableOfContentsHeadings: ArticleHeading[] = [
    ...articleHeadings,
    { id: 'practice-title', label: 'Solve the selected problems', level: 2 },
    ...(knowledgeChecks.length > 0
      ? [{ id: 'knowledge-check-title', label: 'Knowledge check', level: 2 }]
      : []),
    ...outroHeadings,
    ...(content.resources.length > 0
      ? [{ id: 'resources-title', label: 'Extra materials', level: 2 }]
      : []),
  ];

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
            <Link to="/roadmap#algorithms">Algorithms</Link>
            <span aria-hidden="true">/</span>
            <span>Core data structures</span>
          </nav>

          <header className="article-header">
            <p className="article-kicker">Core data structures</p>
            <h1 ref={pageHeadingRef} tabIndex={-1}>
              {content.article.title}
            </h1>
            <p className="article-summary">{content.article.summary}</p>

            <section className="topic-progress" aria-labelledby="topic-progress-title">
              <div className="topic-progress-copy">
                <div>
                  <p id="topic-progress-title">Topic progress</p>
                  <p className="topic-progress-status" aria-live="polite">
                    <strong>{topicProgressPercent}% complete</strong>
                    <span aria-hidden="true"> · </span>
                    {requiredCompletedCount}/{topicCheckpoints.required.length} required
                    {topicCheckpoints.optional.length > 0 ? (
                      <>
                        <span aria-hidden="true"> · </span>
                        {optionalCompletedCount}/{topicCheckpoints.optional.length} optional
                      </>
                    ) : null}
                  </p>
                </div>
                <button
                  className="reset-button topic-reset"
                  type="button"
                  disabled={!hasTopicProgress}
                  onClick={resetTopicProgress}
                >
                  Reset topic
                </button>
              </div>
              <progress
                value={requiredCompletedCount}
                max={topicCheckpoints.required.length}
                aria-label="Arrays and Lists topic progress"
              >
                {topicProgressPercent}%
              </progress>
            </section>
          </header>

          <ArticleTableOfContents headings={tableOfContentsHeadings} />

          <article className="prose">
            <MarkdownArticle
              markdown={content.article.markdown}
              headings={articleHeadings}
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
              const groupProblems = practiceProblems.filter(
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

          {knowledgeChecks.length > 0 ? (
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
          ) : null}

          {content.outroMarkdown === null ? null : (
            <article className="prose prose-outro">
              <MarkdownArticle markdown={content.outroMarkdown} headings={outroHeadings} />
            </article>
          )}

          {content.resources.length > 0 ? (
            <section className="topic-section extra-resources" aria-labelledby="resources-title">
              <header className="topic-section-heading">
                <p>Continue learning</p>
                <h2 id="resources-title" tabIndex={-1}>
                  Extra materials
                </h2>
              </header>
              <ul className="topic-checklist" aria-label="Extra materials">
                {content.resources.map((resource) => (
                  <ResourceItem
                    key={resource.id}
                    resource={resource}
                    checked={completedIds.has(resource.id)}
                    onCheckedChange={setCompleted}
                  />
                ))}
              </ul>
            </section>
          ) : null}

          <nav className="article-navigation" aria-label="Lesson navigation">
            <Link to="/roadmap">
              <span aria-hidden="true">←</span>
              <span>
                <small>Back to</small>
                Algorithms roadmap
              </span>
            </Link>
            <Link
              to={
                contentAccess.kind === 'learner'
                  ? '/learn/algorithms/topics/map'
                  : '/algorithms/map'
              }
            >
              <span>
                <small>Next topic</small>
                Map
              </span>
              <span aria-hidden="true">→</span>
            </Link>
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
        <CurriculumNavigation idPrefix="dialog" />
      </dialog>
    </>
  );
}
