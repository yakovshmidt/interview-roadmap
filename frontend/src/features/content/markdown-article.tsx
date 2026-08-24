import { Children, isValidElement, type ReactNode } from 'react';
import ReactMarkdown from 'react-markdown';
import { Link } from 'react-router';
import remarkGfm from 'remark-gfm';

type MarkdownArticleProps = {
  readonly markdown: string;
  readonly tableLabel?: string;
};

function headingText(children: ReactNode): string {
  return Children.toArray(children)
    .map((child) => {
      if (typeof child === 'string' || typeof child === 'number') {
        return String(child);
      }

      if (isValidElement<{ readonly children?: ReactNode }>(child)) {
        return headingText(child.props.children);
      }

      return '';
    })
    .join(' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function createHeadingId() {
  const headingCounts = new Map<string, number>();

  return (children: ReactNode) => {
    const baseId =
      headingText(children)
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, '-')
        .replace(/^-|-$/g, '') || 'section';
    const occurrence = (headingCounts.get(baseId) ?? 0) + 1;
    headingCounts.set(baseId, occurrence);

    return occurrence === 1 ? baseId : `${baseId}-${String(occurrence)}`;
  };
}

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
  tableLabel = 'Content comparison',
}: MarkdownArticleProps) {
  const headingId = createHeadingId();

  return (
    <ReactMarkdown
      remarkPlugins={[remarkGfm]}
      components={{
        h2: ({ children }) => (
          <h2 id={headingId(children)} tabIndex={-1}>
            {children}
          </h2>
        ),
        h3: ({ children }) => (
          <h3 id={headingId(children)} tabIndex={-1}>
            {children}
          </h3>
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
