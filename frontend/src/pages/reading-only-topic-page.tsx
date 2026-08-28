import { useEffect, useRef } from 'react';
import { Link, useParams } from 'react-router';

import { SiteHeader } from '../components/site-header';
import { readingOnlyMaterials } from '../content/algorithms';
import { ArticleTableOfContents } from '../features/content/article-table-of-contents';
import { MarkdownArticle } from '../features/content/markdown-article';
import { extractMarkdownHeadings } from '../features/content/markdown-headings';
import { useTopicContentPreview } from '../features/content/topic-content-preview';
import { useDocumentTitle } from '../features/navigation/use-document-title';
import { calculateProgressPercent } from '../features/progress/progress';
import { useLocalProgress } from '../features/progress/use-local-progress';
import { NotFoundPage } from './not-found-page';

export function ReadingOnlyTopicPage() {
  const { topicKey } = useParams();
  const material = readingOnlyMaterials.find((candidate) => candidate.topicKey === topicKey);

  if (material === undefined) {
    return <NotFoundPage />;
  }

  return <ReadingOnlyTopic material={material} />;
}

function ReadingOnlyTopic({
  material,
}: {
  readonly material: (typeof readingOnlyMaterials)[number];
}) {
  useDocumentTitle(`${material.title} | Interview Roadmap`);

  const pageHeadingRef = useRef<HTMLHeadingElement>(null);
  const contentQuery = useTopicContentPreview(
    material.trackKey,
    material.topicKey,
    material.version,
  );
  const { completedIds, setCompleted, clearCompleted } = useLocalProgress();
  const completedCount = completedIds.has(material.id) ? 1 : 0;
  const progressPercent = calculateProgressPercent(completedCount, 1);

  useEffect(() => {
    if (contentQuery.data !== undefined) {
      window.requestAnimationFrame(() => {
        pageHeadingRef.current?.focus();
      });
    }
  }, [contentQuery.data]);

  if (contentQuery.isPending) {
    return (
      <main className="content-state" aria-busy="true">
        <h1 tabIndex={-1}>Loading foundation article</h1>
        <p>Loading lesson content…</p>
      </main>
    );
  }

  if (contentQuery.isError) {
    return (
      <main className="content-state" role="alert">
        <h1 tabIndex={-1}>Foundation article unavailable</h1>
        <p>Start the local backend with the local profile, then try again.</p>
        <button type="button" onClick={() => void contentQuery.refetch()}>
          Try again
        </button>
      </main>
    );
  }

  const content = contentQuery.data;
  const articleHeadings = extractMarkdownHeadings(content.article.markdown);
  const resetProgress = () => {
    if (window.confirm('Reset this article progress on this device?')) {
      clearCompleted([material.id]);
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
          <Link to="/#algorithms">Algorithms</Link>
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
                <p id="topic-progress-title">Article progress</p>
                <p className="topic-progress-status" aria-live="polite">
                  <strong>{progressPercent}% complete</strong>
                  <span aria-hidden="true"> · </span>
                  {completedCount}/1 article reviewed
                </p>
              </div>
              <button
                className="reset-button topic-reset"
                type="button"
                disabled={completedCount === 0}
                onClick={resetProgress}
              >
                Reset article
              </button>
            </div>
            <progress
              value={completedCount}
              max={1}
              aria-label={`${material.title} article progress`}
            >
              {progressPercent}%
            </progress>
          </section>
        </header>

        <ArticleTableOfContents headings={articleHeadings} />

        <article className="prose">
          <MarkdownArticle markdown={content.article.markdown} headings={articleHeadings} />
        </article>

        <section className="theory-completion" aria-labelledby="article-completion-title">
          <label htmlFor={material.id}>
            <input
              id={material.id}
              type="checkbox"
              checked={completedIds.has(material.id)}
              aria-labelledby="article-completion-title"
              onChange={(event) => {
                setCompleted(material.id, event.target.checked);
              }}
            />
            <span>
              <strong id="article-completion-title">Article reviewed</strong>
              <span>Mark after reading the article shown above.</span>
            </span>
          </label>
        </section>

        <nav className="article-navigation" aria-label="Lesson navigation">
          <Link to="/#algorithms">
            <span aria-hidden="true">←</span>
            <span>
              <small>Back to</small>
              Algorithms roadmap
            </span>
          </Link>
          <Link to={material.next.path}>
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
