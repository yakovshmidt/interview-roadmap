import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';

import { ArticleTableOfContents } from './article-table-of-contents';
import { MarkdownArticle } from './markdown-article';
import { createMarkdownHeadingExtractor, extractMarkdownHeadings } from './markdown-headings';

afterEach(cleanup);

describe('ArticleTableOfContents', () => {
  it('builds nested links from article and structured section headings', async () => {
    const markdown = [
      '# Core concept',
      'Introduction.',
      '## Operations',
      'Details.',
      '### Complexity',
      'More details.',
    ].join('\n\n');

    const { container } = render(
      <main id="lesson-content">
        <ArticleTableOfContents
          headings={[
            ...extractMarkdownHeadings(markdown),
            { id: 'practice', label: 'Practice', level: 2 },
          ]}
        />
        <MarkdownArticle markdown={markdown} />
        <section>
          <h2 id="practice" tabIndex={-1}>
            Practice
          </h2>
        </section>
      </main>,
    );

    const navigation = await screen.findByRole('navigation', { name: 'On this page' });
    expect(container.querySelector('details')).not.toHaveAttribute('open');
    const coreConceptLink = within(navigation).getByRole('link', { name: 'Core concept' });
    const operationsLink = within(navigation).getByRole('link', { name: 'Operations' });
    const complexityLink = within(navigation).getByRole('link', { name: 'Complexity' });

    expect(coreConceptLink).toHaveAttribute('href', '#core-concept');
    expect(operationsLink.closest('ol')?.parentElement).toBe(coreConceptLink.closest('li'));
    expect(complexityLink.closest('ol')?.parentElement).toBe(operationsLink.closest('li'));
    expect(within(navigation).getByRole('link', { name: 'Practice' })).toHaveAttribute(
      'href',
      '#practice',
    );

    fireEvent.click(complexityLink);
    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Complexity' })).toHaveFocus();
    });
  });

  it('stays hidden when a material has no navigable headings', () => {
    render(
      <main id="heading-free-content">
        <ArticleTableOfContents headings={[]} />
        <p>Short material without sections.</p>
      </main>,
    );

    expect(screen.queryByRole('navigation', { name: 'On this page' })).not.toBeInTheDocument();
  });

  it('ignores heading-like text inside fenced code and keeps duplicate anchors unique', () => {
    expect(
      extractMarkdownHeadings(
        ['## **Complexity**', '```markdown', '## Not a heading', '```', '## Complexity'].join('\n'),
      ),
    ).toEqual([
      { id: 'complexity', label: 'Complexity', level: 2, sourceLine: 1 },
      { id: 'complexity-2', label: 'Complexity', level: 2, sourceLine: 5 },
    ]);
  });

  it('uses CommonMark rules for indented, setext, and fenced headings', () => {
    expect(
      extractMarkdownHeadings(
        [
          '   ## Indented ATX',
          'Setext heading',
          '==============',
          '````markdown',
          '## Not a heading',
          '```',
          '## Still inside the fence',
          '````',
          '## Final heading',
        ].join('\n'),
      ),
    ).toEqual([
      { id: 'indented-atx', label: 'Indented ATX', level: 2, sourceLine: 1 },
      { id: 'setext-heading', label: 'Setext heading', level: 1, sourceLine: 2 },
      { id: 'final-heading', label: 'Final heading', level: 2, sourceLine: 9 },
    ]);
  });

  it('keeps heading ids unique across separately stored article sections', () => {
    const extractHeadings = createMarkdownHeadingExtractor();

    expect(extractHeadings('## Repeated heading')[0]?.id).toBe('repeated-heading');
    expect(extractHeadings('## Repeated heading')[0]?.id).toBe('repeated-heading-2');
  });
});
