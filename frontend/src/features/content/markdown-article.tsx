import ReactMarkdown from 'react-markdown';
import { Link } from 'react-router';
import remarkGfm from 'remark-gfm';

import { extractMarkdownHeadings, type MarkdownHeading } from './markdown-headings';

type MarkdownArticleProps = {
  readonly markdown: string;
  readonly headings?: readonly MarkdownHeading[];
  readonly tableLabel?: string;
};

function linkKind(href: string | undefined): 'app' | 'external' | 'other' {
  if (href === undefined) {
    return 'other';
  }

  try {
    const url = new URL(href, window.location.href);
    const isHttp = url.protocol === 'http:' || url.protocol === 'https:';

    if (isHttp && url.origin !== window.location.origin) {
      return 'external';
    }

    if (isHttp && href.startsWith('/') && !href.startsWith('//')) {
      return 'app';
    }
  } catch {
    return 'other';
  }

  return 'other';
}

export function MarkdownArticle({
  markdown,
  headings = extractMarkdownHeadings(markdown),
  tableLabel = 'Content comparison',
}: MarkdownArticleProps) {
  const headingIdsByLine = new Map(headings.map(({ id, sourceLine }) => [sourceLine, id]));
  const headingId = (sourceLine: number | undefined) =>
    headingIdsByLine.get(sourceLine ?? -1) ?? 'section';

  return (
    <ReactMarkdown
      remarkPlugins={[remarkGfm]}
      components={{
        h1: ({ children, node }) => (
          <h1 id={headingId(node?.position?.start.line)} tabIndex={-1}>
            {children}
          </h1>
        ),
        h2: ({ children, node }) => (
          <h2 id={headingId(node?.position?.start.line)} tabIndex={-1}>
            {children}
          </h2>
        ),
        h3: ({ children, node }) => (
          <h3 id={headingId(node?.position?.start.line)} tabIndex={-1}>
            {children}
          </h3>
        ),
        h4: ({ children, node }) => (
          <h4 id={headingId(node?.position?.start.line)} tabIndex={-1}>
            {children}
          </h4>
        ),
        a: ({ children, href }) => {
          const kind = linkKind(href);

          if (kind === 'app' && href !== undefined) {
            return <Link to={href}>{children}</Link>;
          }

          const isExternal = kind === 'external';

          return (
            <a
              href={href}
              target={isExternal ? '_blank' : undefined}
              rel={isExternal ? 'nofollow noopener noreferrer' : undefined}
            >
              {children}
              {isExternal ? (
                <>
                  <span aria-hidden="true"> ↗</span>
                  <span className="visually-hidden"> (opens in a new tab)</span>
                </>
              ) : null}
            </a>
          );
        },
        pre: ({ children }) => (
          <div className="code-scroll" tabIndex={0} aria-label="Scrollable code example">
            <pre>{children}</pre>
          </div>
        ),
        table: ({ children }) => (
          <div className="table-scroll" tabIndex={0} aria-label={`Scrollable ${tableLabel}`}>
            <table>
              <caption className="visually-hidden">{tableLabel}</caption>
              {children}
            </table>
          </div>
        ),
        th: ({ children }) => <th scope="col">{children}</th>,
      }}
    >
      {markdown}
    </ReactMarkdown>
  );
}
