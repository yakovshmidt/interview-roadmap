import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { appRoutes } from './app/router';

const storageKey = 'interview-roadmap.prototype-0.completed';

function renderRoute(path = '/') {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] });

  return {
    router,
    ...render(<RouterProvider router={router} />),
  };
}

describe('Interview Roadmap routes', () => {
  beforeEach(() => {
    window.localStorage.clear();
    document.body.classList.remove('dialog-open');
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('keeps the roadmap concise and links to the first topic', () => {
    renderRoute();

    expect(screen.getByRole('heading', { name: 'Interview Roadmap' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Arrays & Lists/ })).toHaveAttribute(
      'href',
      '/algorithms/arrays-and-lists',
    );
    expect(screen.queryByRole('checkbox', { name: 'Arrays & Lists' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /on LeetCode/ })).not.toBeInTheDocument();
    expect(screen.getByRole('progressbar', { name: 'Path progress' })).toHaveAttribute('max', '24');
  });

  it('navigates to the topic reader and focuses its heading', async () => {
    const { router } = renderRoute();

    fireEvent.click(screen.getByRole('link', { name: /Arrays & Lists/ }));

    const topicHeading = await screen.findByRole('heading', { name: 'Arrays & Lists' });
    expect(router.state.location.pathname).toBe('/algorithms/arrays-and-lists');
    await waitFor(() => {
      expect(topicHeading).toHaveFocus();
    });
    expect(screen.getAllByRole('link', { name: /on LeetCode/ })).toHaveLength(19);
    expect(
      screen.getByRole('progressbar', { name: 'Arrays and Lists topic progress' }),
    ).toHaveAttribute('max', '21');
  });

  it('renders the reader article with accessible code and table context', () => {
    renderRoute('/algorithms/arrays-and-lists');

    expect(screen.getByRole('heading', { name: 'Arrays', level: 2 })).toHaveAttribute(
      'id',
      'arrays',
    );
    expect(screen.getAllByLabelText('Scrollable code example')).toHaveLength(4);
    expect(
      screen.getByRole('table', { name: 'Array and linked list operation comparison' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Common interview traps' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Wrapping up' })).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: /opens in a new tab/ })).toHaveLength(23);
    expect(screen.getAllByText('Show answer')).toHaveLength(4);
  });

  it('honours header hash navigation and the home link', async () => {
    const { router } = renderRoute('/algorithms/arrays-and-lists');

    fireEvent.click(
      within(screen.getByRole('navigation', { name: 'Primary navigation' })).getByRole('link', {
        name: 'Algorithms',
      }),
    );

    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/');
      expect(router.state.location.hash).toBe('#algorithms');
      expect(document.getElementById('algorithms')).toHaveFocus();
    });

    fireEvent.click(screen.getByRole('link', { name: 'Interview Roadmap home' }));
    await waitFor(() => {
      expect(router.state.location.hash).toBe('');
      expect(screen.getByRole('heading', { name: 'Interview Roadmap' })).toHaveFocus();
    });
  });

  it('supports direct topic and not-found routes', () => {
    const { unmount } = renderRoute('/algorithms/arrays-and-lists');
    expect(screen.getByRole('heading', { name: 'Arrays & Lists' })).toBeInTheDocument();

    unmount();
    renderRoute('/missing');
    expect(
      screen.getByRole('heading', { name: 'This roadmap page does not exist.' }),
    ).toBeInTheDocument();
    expect(document.title).toBe('Page not found | Interview Roadmap');
  });

  it('falls back to the page heading for malformed or unknown fragments', async () => {
    const { unmount } = renderRoute('/#%');

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Interview Roadmap' })).toHaveFocus();
    });

    unmount();
    renderRoute('/#missing');
    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Interview Roadmap' })).toHaveFocus();
    });
  });

  it('does not purge a topic checkpoint while the roadmap is mounted', async () => {
    window.localStorage.setItem(
      storageKey,
      JSON.stringify(['problem-product-of-array-except-self']),
    );

    const { unmount } = renderRoute();

    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toContain(
        'problem-product-of-array-except-self',
      );
    });

    unmount();
    renderRoute('/algorithms/arrays-and-lists');
    expect(
      screen.getByRole('checkbox', { name: /238. Product of Array Except Self/ }),
    ).toBeChecked();
  });

  it('reveals an authored answer and updates topic progress', () => {
    renderRoute('/algorithms/arrays-and-lists');

    const firstQuestion = screen
      .getByText('What is the time complexity of accessing arr[k] in an array?')
      .closest('article');

    if (firstQuestion === null) {
      throw new Error('Expected the first knowledge-check article to exist');
    }

    fireEvent.click(within(firstQuestion).getByText('Show answer'));
    expect(within(firstQuestion).getByText('O(1)')).toBeVisible();

    fireEvent.click(
      within(firstQuestion).getByRole('checkbox', {
        name: 'Mark reviewed: What is the time complexity of accessing arr[k] in an array?',
      }),
    );
    expect(screen.getByText(/1\/21 required/)).toBeInTheDocument();
  });

  it('keeps optional hard problems outside required topic progress', () => {
    renderRoute('/algorithms/arrays-and-lists');

    expect(screen.getByText(/0\/21 required/)).toBeInTheDocument();
    expect(screen.getByText(/0\/3 optional/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('checkbox', { name: '4. Median of Two Sorted Arrays' }));

    expect(screen.getByText(/0\/21 required/)).toBeInTheDocument();
    expect(screen.getByText(/1\/3 optional/)).toBeInTheDocument();
  });

  it('presents practice before the owner-selected knowledge check', () => {
    renderRoute('/algorithms/arrays-and-lists');

    const practiceHeading = screen.getByRole('heading', { name: 'Solve the selected problems' });
    const knowledgeHeading = screen.getByRole('heading', { name: 'Knowledge check' });

    expect(practiceHeading.compareDocumentPosition(knowledgeHeading)).toBe(
      Node.DOCUMENT_POSITION_FOLLOWING,
    );
  });

  it('resets only the topic after confirmation', async () => {
    window.localStorage.setItem(
      storageKey,
      JSON.stringify(['material-effective-leetcode', 'problem-plus-one']),
    );
    const confirmReset = vi.spyOn(window, 'confirm').mockReturnValue(false);
    renderRoute('/algorithms/arrays-and-lists');

    fireEvent.click(screen.getByRole('button', { name: 'Reset topic' }));
    expect(screen.getByRole('checkbox', { name: /66. Plus One/ })).toBeChecked();

    confirmReset.mockReturnValue(true);
    fireEvent.click(screen.getByRole('button', { name: 'Reset topic' }));

    expect(screen.getByRole('checkbox', { name: /66. Plus One/ })).not.toBeChecked();
    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toContain('material-effective-leetcode');
      expect(window.localStorage.getItem(storageKey)).not.toContain('problem-plus-one');
    });
  });

  it('does not present the whole topic as complete after only theory is reviewed', async () => {
    const { router } = renderRoute('/algorithms/arrays-and-lists');

    fireEvent.click(screen.getByRole('checkbox', { name: 'Theory reviewed' }));
    fireEvent.click(screen.getByRole('link', { name: /Back to Algorithms roadmap/ }));

    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/');
    });
    expect(screen.getByRole('link', { name: /Arrays & Lists/ })).toHaveAccessibleName(
      /Topic not completed/,
    );
  });

  it('clears all local progress from the roadmap only after confirmation', async () => {
    window.localStorage.setItem(
      storageKey,
      JSON.stringify(['material-effective-leetcode', 'problem-plus-one']),
    );
    const confirmReset = vi.spyOn(window, 'confirm').mockReturnValue(false);
    renderRoute();

    fireEvent.click(screen.getByRole('button', { name: 'Reset progress' }));
    expect(window.localStorage.getItem(storageKey)).toContain('problem-plus-one');

    confirmReset.mockReturnValue(true);
    fireEvent.click(screen.getByRole('button', { name: 'Reset progress' }));

    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toBe('[]');
    });
    expect(screen.getByRole('button', { name: 'Reset progress' })).toBeDisabled();
  });

  it('opens the curriculum dialog with unique labels and focuses a selected section', async () => {
    renderRoute('/algorithms/arrays-and-lists');

    const curriculumButton = screen.getByRole('button', { name: 'Curriculum' });
    fireEvent.click(curriculumButton);

    const dialog = screen.getByRole('dialog', { name: 'Algorithms curriculum' });
    expect(dialog).toBeVisible();
    expect(document.body).toHaveClass('dialog-open');
    expect(document.querySelectorAll('#sidebar-curriculum-foundations-title')).toHaveLength(1);
    expect(document.querySelectorAll('#dialog-curriculum-foundations-title')).toHaveLength(1);

    fireEvent.click(within(dialog).getByRole('link', { name: 'Practice' }));

    await waitFor(() => {
      expect(dialog).not.toBeVisible();
      expect(screen.getByRole('heading', { name: 'Solve the selected problems' })).toHaveFocus();
    });
    expect(document.body).not.toHaveClass('dialog-open');
  });

  it('moves focus from the desktop outline to the selected section', async () => {
    renderRoute('/algorithms/arrays-and-lists');

    const sidebar = screen.getByRole('complementary');
    fireEvent.click(within(sidebar).getByRole('link', { name: 'Practice' }));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Solve the selected problems' })).toHaveFocus();
    });
  });

  it('restores the curriculum trigger after closing the dialog backdrop', async () => {
    renderRoute('/algorithms/arrays-and-lists');

    const curriculumButton = screen.getByRole('button', { name: 'Curriculum' });
    fireEvent.click(curriculumButton);
    const dialog = screen.getByRole('dialog', { name: 'Algorithms curriculum' });

    fireEvent.click(dialog);

    await waitFor(() => {
      expect(dialog).not.toBeVisible();
      expect(curriculumButton).toHaveAttribute('aria-expanded', 'false');
      expect(curriculumButton).toHaveFocus();
    });
    expect(document.body).not.toHaveClass('dialog-open');
  });
});
