import type { ArticleHeading } from './markdown-headings';

type HeadingNode = {
  readonly id: string;
  readonly label: string;
  readonly level: number;
  readonly children: HeadingNode[];
};

type ArticleTableOfContentsProps = {
  readonly headings: readonly ArticleHeading[];
};

function buildHeadingTree(headings: readonly Omit<HeadingNode, 'children'>[]): HeadingNode[] {
  const roots: HeadingNode[] = [];
  const ancestors: HeadingNode[] = [];

  for (const heading of headings) {
    const node: HeadingNode = { ...heading, children: [] };

    let nearestAncestor = ancestors[ancestors.length - 1];
    while (nearestAncestor !== undefined && nearestAncestor.level >= node.level) {
      ancestors.pop();
      nearestAncestor = ancestors[ancestors.length - 1];
    }

    const parent = ancestors[ancestors.length - 1];
    if (parent === undefined) {
      roots.push(node);
    } else {
      parent.children.push(node);
    }
    ancestors.push(node);
  }

  return roots;
}

function HeadingLinks({ nodes }: { readonly nodes: readonly HeadingNode[] }) {
  return (
    <ol>
      {nodes.map((node) => (
        <li key={node.id}>
          <a
            href={`#${node.id}`}
            onClick={(event) => {
              const target = document.getElementById(node.id);
              if (target === null) {
                return;
              }

              event.preventDefault();
              window.history.pushState(null, '', `#${node.id}`);
              target.scrollIntoView({ block: 'start' });
              target.focus({ preventScroll: true });
            }}
          >
            {node.label}
          </a>
          {node.children.length > 0 ? <HeadingLinks nodes={node.children} /> : null}
        </li>
      ))}
    </ol>
  );
}

export function ArticleTableOfContents({ headings }: ArticleTableOfContentsProps) {
  if (headings.length === 0) {
    return null;
  }

  const headingTree = buildHeadingTree(headings);

  return (
    <>
      <nav
        className="article-table-of-contents article-table-of-contents-desktop"
        aria-label="On this page"
      >
        <p className="article-table-of-contents-title">On this page</p>
        <HeadingLinks nodes={headingTree} />
      </nav>
      <details className="article-table-of-contents article-table-of-contents-mobile">
        <summary>On this page</summary>
        <div className="article-table-of-contents-mobile-links">
          <HeadingLinks nodes={headingTree} />
        </div>
      </details>
    </>
  );
}
