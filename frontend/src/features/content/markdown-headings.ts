import { toString } from 'mdast-util-to-string';
import remarkGfm from 'remark-gfm';
import remarkParse from 'remark-parse';
import { unified } from 'unified';
import { visit } from 'unist-util-visit';

export type ArticleHeading = {
  readonly id: string;
  readonly label: string;
  readonly level: number;
};

export type MarkdownHeading = ArticleHeading & {
  readonly sourceLine: number;
};

function headingSlug(label: string): string {
  return (
    label
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-|-$/g, '') || 'section'
  );
}

export function createMarkdownHeadingExtractor() {
  const headingCounts = new Map<string, number>();

  return (markdown: string): MarkdownHeading[] => {
    const headings: MarkdownHeading[] = [];
    const syntaxTree = unified().use(remarkParse).use(remarkGfm).parse(markdown);

    visit(syntaxTree, 'heading', (heading) => {
      if (heading.depth > 4 || heading.position === undefined) {
        return;
      }

      const label = toString(heading).replace(/\s+/g, ' ').trim();
      if (label === '') {
        return;
      }

      const baseId = headingSlug(label);
      const occurrence = (headingCounts.get(baseId) ?? 0) + 1;
      headingCounts.set(baseId, occurrence);
      headings.push({
        id: occurrence === 1 ? baseId : `${baseId}-${String(occurrence)}`,
        label,
        level: heading.depth,
        sourceLine: heading.position.start.line,
      });
    });

    return headings;
  };
}

export function extractMarkdownHeadings(markdown: string): MarkdownHeading[] {
  return createMarkdownHeadingExtractor()(markdown);
}
