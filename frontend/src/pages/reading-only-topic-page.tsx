import { useEffect, useRef } from 'react';
import { Link, useParams } from 'react-router';

import { PracticeItem } from '../components/practice-item';
import { ResourceItem } from '../components/resource-item';
import { SiteHeader } from '../components/site-header';
import { readingOnlyMaterials } from '../content/algorithms';
import { ArticleTableOfContents } from '../features/content/article-table-of-contents';
import { MarkdownArticle } from '../features/content/markdown-article';
import {
  type ArticleHeading,
  extractMarkdownHeadings,
} from '../features/content/markdown-headings';
import {
  type TopicContentAccess,
  TopicContentApiError,
  useTopicContent,
} from '../features/content/topic-content-preview';
import { useDocumentTitle } from '../features/navigation/use-document-title';
import { calculateProgressPercent, countCompleted } from '../features/progress/progress';
import {
  getScopedTopicCheckpointId,
  getTopicCheckpointSets,
} from '../features/progress/topic-checkpoints';
import { useTopicProgress } from '../features/progress/use-topic-progress';
import { NotFoundPage } from './not-found-page';

const practiceSourceGroups = ['Easy', 'Medium', 'Hard'] as const;

export function ReadingOnlyTopicPage({
  contentAccess = { kind: 'preview' },
}: {
  readonly contentAccess?: TopicContentAccess;
}) {
  const { topicKey } = useParams();
  const material = readingOnlyMaterials.find((candidate) => candidate.topicKey === topicKey);

  if (material === undefined) {
    return <NotFoundPage />;
  }

  return <ReadingOnlyTopic material={material} contentAccess={contentAccess} />;
}

function ReadingOnlyTopic({
  material,
  contentAccess,
}: {
  readonly material: (typeof readingOnlyMaterials)[number];
  readonly contentAccess: TopicContentAccess;
}) {
  useDocumentTitle(`${material.title} | Interview Roadmap`);

  const pageHeadingRef = useRef<HTMLHeadingElement>(null);
  const stateHeadingRef = useRef<HTMLHeadingElement>(null);
  const contentQuery = useTopicContent(contentAccess, material.trackKey, material.topicKey);
  const progress = useTopicProgress(contentAccess, material.trackKey, material.topicKey);
  const articleCheckpointKey = contentQuery.data?.article.checkpointKey ?? material.id;
  const toItemCheckpointId = (itemId: string) =>
    contentAccess.kind === 'preview'
      ? getScopedTopicCheckpointId(articleCheckpointKey, itemId)
      : itemId;
  const topicCheckpoints =
    contentQuery.data === undefined
      ? { all: [], required: [], optional: [] }
      : getTopicCheckpointSets(contentQuery.data, articleCheckpointKey, toItemCheckpointId);
  const { completedIds, setCompleted, clearCompleted } = progress;
  const requiredCheckpointIds =
    contentAccess.kind === 'learner' ? progress.requiredIds : topicCheckpoints.required;
  const requiredCompletedCount = countCompleted(completedIds, requiredCheckpointIds);
  const optionalCompletedCount = countCompleted(completedIds, topicCheckpoints.optional);
  const topicCompletedCount = countCompleted(completedIds, topicCheckpoints.all);
  const hasTopicProgress = topicCompletedCount > 0;
  const progressPercent = calculateProgressPercent(
    requiredCompletedCount,
    requiredCheckpointIds.length,
  );

  useEffect(() => {
    if (contentQuery.data !== undefined && !progress.isPending) {
      window.requestAnimationFrame(() => {
        pageHeadingRef.current?.focus();
      });
    }
  }, [contentQuery.data, progress.isPending]);

  useEffect(() => {
    if (contentQuery.isError || progress.isLoadError) {
      window.requestAnimationFrame(() => stateHeadingRef.current?.focus());
    }
  }, [contentQuery.isError, progress.isLoadError]);

  if (contentQuery.isPending || progress.isPending) {
    return (
      <main className="content-state" aria-busy="true">
        <h1 ref={stateHeadingRef} tabIndex={-1}>
          Loading foundation article
        </h1>
        <p>Loading lesson content…</p>
      </main>
    );
  }

  if (contentQuery.isError || progress.isLoadError) {
    const inaccessible =
      contentAccess.kind === 'learner' &&
      contentQuery.error instanceof TopicContentApiError &&
      contentQuery.error.status === 404;
    return (
      <main className="content-state" role="alert">
        <h1 ref={stateHeadingRef} tabIndex={-1}>
          Foundation article unavailable
        </h1>
        <p>
          {inaccessible
            ? 'This topic is not available in your roadmap.'
            : 'Lesson content could not be loaded. Try again.'}
        </p>
        {inaccessible ? (
          <Link to="/roadmap/algorithms">Return to your roadmap</Link>
        ) : (
          <button
            type="button"
            onClick={() => {
              void contentQuery.refetch();
              progress.retry();
            }}
          >
            Try again
          </button>
        )}
      </main>
    );
  }

  const content = contentQuery.data;
  const articleHeadings = extractMarkdownHeadings(content.article.markdown);
  const hasStructuredChecklists = content.problems.length > 0 || content.resources.length > 0;
  const tableOfContentsHeadings: ArticleHeading[] = [
    ...articleHeadings,
    ...(content.problems.length > 0
      ? [{ id: 'practice-title', label: 'Solve the selected problems', level: 2 }]
      : []),
    ...(content.resources.length > 0
      ? [{ id: 'resources-title', label: 'Extra materials', level: 2 }]
      : []),
  ];
  const resetProgress = () => {
    const prompt = hasStructuredChecklists
      ? `Reset ${content.article.title} progress?`
      : 'Reset this article progress?';

    if (window.confirm(prompt)) {
      clearCompleted(topicCheckpoints.all);
    }
  };

  return (
    <>
      <a className="skip-link" href="#article-content">
        Skip to article
      </a>
      <SiteHeader />

      <main className="reading-only-page" id="article-content" tabIndex={-1}>
        <nav className="breadcrumbs" aria-label="Breadcrumb">
          <Link to="/roadmap/algorithms">Algorithms</Link>
          <span aria-hidden="true">/</span>
          <span>{material.section}</span>
        </nav>

        <header className="article-header">
          <p className="article-kicker">{material.section}</p>
          <h1 ref={pageHeadingRef} tabIndex={-1}>
            {content.article.title}
          </h1>
          <p className="article-summary">{content.article.summary}</p>

          <section className="topic-progress" aria-labelledby="topic-progress-title">
            <div className="topic-progress-copy">
              <div>
                <p id="topic-progress-title">
                  {hasStructuredChecklists ? 'Topic progress' : 'Article progress'}
                </p>
                <p className="topic-progress-status" aria-live="polite">
                  <strong>{progressPercent}% complete</strong>
                  <span aria-hidden="true"> · </span>
                  {hasStructuredChecklists ? (
                    <>
                      {requiredCompletedCount}/{requiredCheckpointIds.length} required
                      {topicCheckpoints.optional.length > 0 ? (
                        <>
                          <span aria-hidden="true"> · </span>
                          {optionalCompletedCount}/{topicCheckpoints.optional.length} optional
                        </>
                      ) : null}
                    </>
                  ) : (
                    <>{requiredCompletedCount}/1 article reviewed</>
                  )}
                </p>
              </div>
              <button
                className="reset-button topic-reset"
                type="button"
                aria-label={
                  hasStructuredChecklists ? 'Reset topic progress' : 'Reset article progress'
                }
                disabled={!hasTopicProgress}
                onClick={resetProgress}
              >
                {hasStructuredChecklists ? 'Reset topic' : 'Reset article'}
              </button>
            </div>
            <progress
              value={requiredCompletedCount}
              max={requiredCheckpointIds.length}
              aria-label={`${material.title} ${hasStructuredChecklists ? 'topic' : 'article'} progress`}
            >
              {progressPercent}%
            </progress>
            {progress.hasSaveError ? (
              <p className="progress-save-error" role="alert">
                Progress could not be saved. Try the checkbox again.
              </p>
            ) : null}
          </section>
        </header>

        <ArticleTableOfContents headings={tableOfContentsHeadings} />

        <article className="prose">
          <MarkdownArticle markdown={content.article.markdown} headings={articleHeadings} />
        </article>

        <section className="theory-completion" aria-labelledby="article-completion-title">
          <label htmlFor={articleCheckpointKey}>
            <input
              id={articleCheckpointKey}
              type="checkbox"
              checked={completedIds.has(articleCheckpointKey)}
              aria-labelledby="article-completion-title"
              onChange={(event) => {
                setCompleted(articleCheckpointKey, event.target.checked);
              }}
            />
            <span>
              <strong id="article-completion-title">Article reviewed</strong>
              <span>Mark after reading the article shown above.</span>
            </span>
          </label>
        </section>

        {content.problems.length > 0 ? (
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
              const groupProblems = content.problems.filter(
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
                        checked={completedIds.has(toItemCheckpointId(problem.id))}
                        onCheckedChange={(_itemId, checked) => {
                          setCompleted(toItemCheckpointId(problem.id), checked);
                        }}
                      />
                    ))}
                  </ul>
                </section>
              );
            })}
          </section>
        ) : null}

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
                  checked={completedIds.has(toItemCheckpointId(resource.id))}
                  onCheckedChange={(_itemId, checked) => {
                    setCompleted(toItemCheckpointId(resource.id), checked);
                  }}
                />
              ))}
            </ul>
          </section>
        ) : null}

        <nav className="article-navigation" aria-label="Lesson navigation">
          <Link to="/roadmap/algorithms">
            <span aria-hidden="true">←</span>
            <span>
              <small>Back to</small>
              Algorithms roadmap
            </span>
          </Link>
          <Link to={topicPath(material.next.path, contentAccess)}>
            <span>
              <small>Next topic</small>
              {material.next.title}
            </span>
            <span aria-hidden="true">→</span>
          </Link>
        </nav>
      </main>
    </>
  );
}

function topicPath(path: string, contentAccess: TopicContentAccess): string {
  if (contentAccess.kind === 'preview' || !path.startsWith('/algorithms/')) {
    return path;
  }
  return `/learn/algorithms/topics/${path.slice('/algorithms/'.length)}`;
}
