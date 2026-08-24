import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';

import { MarkdownArticle } from './markdown-article';

describe('MarkdownArticle', () => {
  it('creates stable unique ids for formatted and repeated headings', () => {
    render(
      <MarkdownArticle
        markdown={'## **Time Complexity**\n\nFirst.\n\n## Time Complexity\n\nSecond.'}
      />,
    );

    expect(screen.getAllByRole('heading', { name: 'Time Complexity' })[0]).toHaveAttribute(
      'id',
      'time-complexity',
    );
    expect(screen.getAllByRole('heading', { name: 'Time Complexity' })[1]).toHaveAttribute(
      'id',
      'time-complexity-2',
    );
  });

  it('does not render raw HTML from authored Markdown', () => {
    const { container } = render(<MarkdownArticle markdown={'<script>alert("x")</script>'} />);

    expect(container.querySelector('script')).not.toBeInTheDocument();
    expect(screen.getByText('<script>alert("x")</script>')).toBeInTheDocument();
  });

  it('marks uppercase and protocol-relative external links consistently', () => {
    render(
      <MarkdownArticle
        markdown={'[Uppercase](HTTPS://example.com/one)\n\n[Protocol relative](//example.com/two)'}
      />,
    );

    for (const name of [
      'Uppercase (opens in a new tab)',
      'Protocol relative (opens in a new tab)',
    ]) {
      expect(screen.getByRole('link', { name })).toHaveAttribute('target', '_blank');
      expect(screen.getByRole('link', { name })).toHaveAttribute(
        'rel',
        'nofollow noopener noreferrer',
      );
    }
  });
});
