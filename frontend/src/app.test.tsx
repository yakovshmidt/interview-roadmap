import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { appRoutes } from './app/router';
import { queryClient } from './app/query-client';

const storageKey = 'interview-roadmap.prototype-0.completed';
const anonymousSession = {
  authenticated: false,
  userId: null,
  status: null,
  administrator: false,
};
const activeSession = {
  authenticated: true,
  userId: '5bd85100-f717-4e8a-9f15-d8d18b7a5668',
  status: 'ACTIVE',
  administrator: false,
};

const previewContent = {
  article: {
    title: 'Arrays & Lists',
    summary: 'A contract fixture returned by the local content API.',
    markdown: [
      '## Arrays',
      '~~~python\nfirst()\n~~~',
      '~~~python\nsecond()\n~~~',
      '~~~python\nthird()\n~~~',
      '~~~python\nfourth()\n~~~',
      '| Operation | Array | List |\n| --- | --- | --- |\n| Access | O(1) | O(N) |',
      '## Common interview traps',
      'Read the contract fixture.',
    ].join('\n\n'),
  },
  problems: [
    '26. Remove Duplicates from Sorted Array',
    '66. Plus One',
    '121. Best Time to Buy and Sell Stock',
    '136. Single Number',
    '1480. Running Sum of 1d Array',
    '283. Move Zeroes',
    '1539. Kth Missing Positive Number',
    '15. 3Sum',
    '56. Merge Intervals',
    '88. Merge Sorted Array',
    '215. Kth Largest Element in an Array',
    '347. Top K Frequent Elements',
    '162. Find Peak Element',
    '128. Longest Consecutive Sequence',
    '253. Meeting Rooms II',
    '238. Product of Array Except Self',
    '4. Median of Two Sorted Arrays',
    '239. Sliding Window Maximum',
    '407. Trapping Rain Water II',
  ].map((title, index) => ({
    id: index === 15 ? 'api-only-checkpoint' : `problem-fixture-${String(index + 1)}`,
    position: index + 1,
    requirement: index >= 16 ? 'OPTIONAL' : 'REQUIRED',
    sourceGroup: index < 7 ? 'Easy' : index < 16 ? 'Medium' : 'Hard',
    provider: 'LEETCODE',
    title,
    url: `https://example.test/problems/${String(index + 1)}`,
    note: null,
  })),
  quiz: {
    id: 'quiz-arrays-and-lists',
    title: 'Knowledge check',
    completionPolicy: 'MANUAL',
    questions: [
      'What is the time complexity of accessing arr[k] in an array?',
      'What is the time complexity of inserting at index i in a dynamic array?',
      'What is the time complexity of deleting the first node in a linked list?',
      'Which data structure is more memory efficient: array or linked list?',
    ].map((prompt, index) => ({
      id: `quiz-fixture-${String(index + 1)}`,
      type: 'REVEAL_ANSWER',
      prompt,
      answer: index === 0 ? 'O(1)' : 'It depends.',
    })),
  },
  outroMarkdown: '## Wrapping up\n\nReview the main trade-offs.',
  resources: Array.from({ length: 4 }, (_, index) => ({
    id: `resource-${String(index + 1)}`,
    position: index + 1,
    requirement: index === 0 ? 'REQUIRED' : 'OPTIONAL',
    completionPolicy: 'MANUAL',
    title: `Extra resource ${String(index + 1)}`,
    url: `https://example.test/resources/${String(index + 1)}`,
  })),
};

const foundationPreviewContent = {
  article: {
    title: 'How to Solve LeetCode Problems Effectively',
    summary: 'A repeatable problem-solving process.',
    markdown: [
      '## Before you start',
      'Start with a deliberate process.',
      '## Problem-solving framework',
      '### Read constraints (5 minutes)',
      'Understand the inputs and outputs.',
      '## Wrapping up',
      'Train for speed, accuracy, and clarity.',
    ].join('\n\n'),
  },
  problems: [],
  quiz: null,
  outroMarkdown: null,
  resources: [],
};

const structuredTopicPreviewContent = {
  article: {
    title: 'Map',
    summary: 'Use key-value lookup in interview problems.',
    markdown: '## Map operations\n\nRead the map article.',
  },
  problems: [
    {
      id: 'problem-two-sum',
      position: 1,
      requirement: 'REQUIRED',
      sourceGroup: 'Easy',
      provider: 'LEETCODE',
      title: '1. Two Sum',
      url: 'https://leetcode.com/problems/two-sum/',
      note: null,
    },
    {
      id: 'problem-lfu-cache',
      position: 2,
      requirement: 'OPTIONAL',
      sourceGroup: 'Hard',
      provider: 'LEETCODE',
      title: '460. LFU Cache',
      url: 'https://leetcode.com/problems/lfu-cache/',
      note: null,
    },
  ],
  quiz: null,
  outroMarkdown: null,
  resources: [
    {
      id: 'resource-map-guide',
      position: 1,
      requirement: 'OPTIONAL',
      completionPolicy: 'MANUAL',
      title: 'Map guide',
      url: 'https://example.test/map-guide',
    },
    {
      id: 'resource-map-reference',
      position: 2,
      requirement: 'RECOMMENDED',
      completionPolicy: 'MANUAL',
      title: 'Map reference',
      url: 'https://example.test/map-reference',
    },
  ],
};

const publicTracks = {
  tracks: [
    {
      key: 'algorithms',
      title: 'Algorithms',
      topics: [
        {
          key: 'leetcode-problem-solving',
          title: 'How to Solve LeetCode Problems Effectively',
          summary: 'A foundation article returned by the public catalogue.',
          position: 1,
          kind: 'MATERIAL',
          children: [],
        },
        {
          key: 'map',
          title: 'Maps from API',
          summary: 'A second topic returned by the public catalogue.',
          position: 3,
          kind: 'MATERIAL',
          children: [],
        },
        {
          key: 'arrays-and-lists',
          title: 'Arrays & Lists from API',
          summary: 'A topic summary returned by the public catalogue.',
          position: 2,
          kind: 'MATERIAL',
          children: [],
        },
      ],
    },
  ],
};

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function renderRoute(path = '/') {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] });

  return {
    router,
    ...render(<RouterProvider router={router} />),
  };
}

function grantAlgorithmsInTestSession() {
  queryClient.setQueryData(['session'], activeSession);
  queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
}

describe('Interview Roadmap routes', () => {
  beforeEach(() => {
    queryClient.clear();
    window.localStorage.clear();
    document.body.classList.remove('dialog-open');
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) =>
        Promise.resolve(
          jsonResponse(
            input === '/api/v1/public/tracks' || input === '/api/v1/learn/tracks'
              ? publicTracks
              : input === '/api/v1/preview/tracks/algorithms/topics/leetcode-problem-solving'
                ? foundationPreviewContent
                : previewContent,
          ),
        ),
      ),
    );
    queryClient.setQueryData(['preview-content', 'algorithms', 'arrays-and-lists'], previewContent);
    queryClient.setQueryData(
      ['preview-content', 'algorithms', 'leetcode-problem-solving'],
      foundationPreviewContent,
    );
    queryClient.setQueryData(
      ['preview-content', 'algorithms', 'map'],
      structuredTopicPreviewContent,
    );
    queryClient.setQueryData(['preview-content', 'algorithms', 'time-complexity'], {
      ...foundationPreviewContent,
      article: {
        ...foundationPreviewContent.article,
        title: 'Time Complexity and Big O Notation',
      },
    });
    queryClient.setQueryData(['public-tracks'], publicTracks.tracks);
    queryClient.setQueryData(['session'], anonymousSession);
  });

  afterEach(() => {
    cleanup();
    queryClient.clear();
    vi.restoreAllMocks();
  });

  it('renders the public Blueprint landing without exposing curriculum', () => {
    renderRoute('/');

    expect(screen.getByRole('heading', { name: 'Move your career forward.' })).toHaveFocus();
    expect(screen.getByText(/community for IT professionals/)).toBeInTheDocument();
    expect(
      screen.getByRole('heading', {
        level: 2,
        name: /focused community built around professional growth/,
      }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 2, name: 'Frequently asked questions' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 3, name: 'Local connections' }),
    ).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: 'Join the Community' })).toHaveLength(2);
    for (const applicationLink of screen.getAllByRole('link', { name: 'Join the Community' })) {
      expect(applicationLink).toHaveAttribute('href', 'https://forms.gle/RgAGoMB6h6xy8tnX6');
    }
    expect(screen.queryByText('Arrays & Lists from API')).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Login' })).toHaveAttribute('href', '/login');
    expect(screen.queryByText('Community applications coming soon')).not.toBeInTheDocument();
    expect(screen.queryByText('Career support')).not.toBeInTheDocument();
  });

  it('renders structured checklists on a regular topic page', async () => {
    window.localStorage.setItem(storageKey, JSON.stringify(['problem-two-sum']));
    renderRoute('/algorithms/map');

    expect(
      screen.getByRole('heading', { name: 'Solve the selected problems' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: '1. Two Sum' })).not.toBeChecked();
    expect(screen.getByText('Hard · Optional')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Extra materials' })).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: 'Map guide' })).not.toBeChecked();
    expect(screen.getByText('Recommended')).toBeInTheDocument();
    expect(screen.getByText(/0\/2 required/)).toBeInTheDocument();
    expect(screen.getByText(/0\/2 optional/)).toBeInTheDocument();
    const progress = screen.getByRole('progressbar', { name: 'Map topic progress' });

    fireEvent.click(screen.getByRole('checkbox', { name: 'Map reference' }));

    expect(screen.getByRole('checkbox', { name: 'Map reference' })).toBeChecked();
    expect(screen.getByText(/0\/2 required/)).toBeInTheDocument();
    expect(screen.getByText(/0\/2 optional/)).toBeInTheDocument();
    expect(progress).toHaveAttribute('value', '0');
    expect(progress).toHaveAttribute('max', '2');
    expect(window.localStorage.getItem(storageKey)).toContain(
      'material-map:resource-map-reference',
    );
    expect(window.localStorage.getItem(storageKey)).not.toContain('material-map:complete');

    fireEvent.click(screen.getByRole('checkbox', { name: '1. Two Sum' }));
    fireEvent.click(screen.getByRole('checkbox', { name: 'Map guide' }));

    expect(screen.getByText(/1\/2 required/)).toBeInTheDocument();
    expect(screen.getByText(/1\/2 optional/)).toBeInTheDocument();
    expect(window.localStorage.getItem(storageKey)).toContain('material-map:problem-two-sum');
    expect(window.localStorage.getItem(storageKey)).toContain('material-map:resource-map-guide');
    expect(window.localStorage.getItem(storageKey)).not.toContain('material-map:complete');

    fireEvent.click(screen.getByRole('checkbox', { name: 'Article reviewed' }));
    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toContain('material-map:complete');
    });

    const outline = screen.getByRole('navigation', { name: 'On this page' });
    fireEvent.click(within(outline).getByRole('link', { name: 'Extra materials' }));
    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Extra materials' })).toHaveFocus();
    });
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

  it('honours the Blueprint home link', async () => {
    const { router } = renderRoute('/algorithms/arrays-and-lists');

    fireEvent.click(screen.getByRole('link', { name: 'Blueprint home' }));
    await waitFor(() => {
      expect(router.state.location.hash).toBe('');
      expect(screen.getByRole('heading', { name: 'Move your career forward.' })).toHaveFocus();
    });
  });

  it('supports direct topic and not-found routes', async () => {
    const { unmount: unmountArrays } = renderRoute('/algorithms/arrays-and-lists');
    expect(screen.getByRole('heading', { name: 'Arrays & Lists' })).toBeInTheDocument();

    unmountArrays();
    const { unmount: unmountMissing } = renderRoute('/missing');
    expect(
      screen.getByRole('heading', { name: 'This roadmap page does not exist.' }),
    ).toBeInTheDocument();
    expect(document.title).toBe('Page not found | Interview Roadmap');

    unmountMissing();
    queryClient.setQueryData(['preview-content', 'algorithms', 'time-complexity', 1], {
      ...foundationPreviewContent,
      article: {
        ...foundationPreviewContent.article,
        title: 'Time Complexity and Big O Notation',
      },
    });
    renderRoute('/algorithms/time-complexity');
    expect(
      screen.getByRole('heading', { name: 'Time Complexity and Big O Notation' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Algorithms' })).toHaveAttribute(
      'href',
      '/roadmap#algorithms',
    );

    cleanup();
    renderRoute('/algorithms/dynamic-programming');
    expect(
      await screen.findByRole('link', { name: /Next topic Algorithms roadmap/ }),
    ).toHaveAttribute('href', '/roadmap#algorithms');
  });

  it('falls back to the page heading for malformed or unknown fragments', async () => {
    const { unmount } = renderRoute('/#%');

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Move your career forward.' })).toHaveFocus();
    });

    unmount();
  });

  it('does not purge a topic checkpoint while the roadmap is mounted', async () => {
    grantAlgorithmsInTestSession();
    window.localStorage.setItem(storageKey, JSON.stringify(['api-only-checkpoint']));

    const { unmount } = renderRoute('/roadmap');

    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toContain('api-only-checkpoint');
    });

    unmount();
    renderRoute('/algorithms/arrays-and-lists');
    expect(
      screen.getByRole('checkbox', { name: /238. Product of Array Except Self/ }),
    ).toBeChecked();
  });

  it('keeps and resets a manually completed material topic from its reader', async () => {
    grantAlgorithmsInTestSession();
    const { router } = renderRoute('/roadmap');

    const topicCheckbox = screen.getByRole('checkbox', { name: 'Arrays & Lists from API' });
    expect(topicCheckbox).not.toBeChecked();

    fireEvent.click(topicCheckbox);

    expect(topicCheckbox).toBeChecked();
    expect(window.localStorage.getItem(storageKey)).toContain('material-array-list:complete');
    expect(window.localStorage.getItem(storageKey)).toContain(
      'material-array-list:complete:manual',
    );
    expect(
      screen.getByRole('link', { name: /Topic completed\. Arrays & Lists from API/ }),
    ).toBeInTheDocument();

    fireEvent.click(
      screen.getByRole('link', { name: /Topic completed\. Arrays & Lists from API/ }),
    );
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/learn/algorithms/topics/arrays-and-lists');
    });

    fireEvent.click(await screen.findByRole('link', { name: /Back to Algorithms roadmap/ }));
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap');
    });
    expect(screen.getByRole('checkbox', { name: 'Arrays & Lists from API' })).toBeChecked();

    fireEvent.click(
      screen.getByRole('link', { name: /Topic completed\. Arrays & Lists from API/ }),
    );
    const resetButton = await screen.findByRole('button', { name: 'Reset topic' });
    expect(resetButton).toBeEnabled();

    vi.spyOn(window, 'confirm').mockReturnValue(true);
    fireEvent.click(resetButton);
    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).not.toContain('material-array-list:complete');
    });

    fireEvent.click(screen.getByRole('link', { name: /Back to Algorithms roadmap/ }));
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap');
    });
    expect(screen.getByRole('checkbox', { name: 'Arrays & Lists from API' })).not.toBeChecked();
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
    expect(screen.getByText(/1\/22 required/)).toBeInTheDocument();
  });

  it('keeps optional hard problems outside required topic progress', () => {
    renderRoute('/algorithms/arrays-and-lists');

    expect(screen.getByText(/0\/22 required/)).toBeInTheDocument();
    expect(screen.getByText(/0\/6 optional/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('checkbox', { name: '4. Median of Two Sorted Arrays' }));

    expect(screen.getByText(/0\/22 required/)).toBeInTheDocument();
    expect(screen.getByText(/1\/6 optional/)).toBeInTheDocument();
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
      JSON.stringify(['material-leetcode-problem-solving', 'problem-fixture-2']),
    );
    const confirmReset = vi.spyOn(window, 'confirm').mockReturnValue(false);
    renderRoute('/algorithms/arrays-and-lists');

    fireEvent.click(screen.getByRole('button', { name: 'Reset topic' }));
    expect(screen.getByRole('checkbox', { name: /66. Plus One/ })).toBeChecked();

    confirmReset.mockReturnValue(true);
    fireEvent.click(screen.getByRole('button', { name: 'Reset topic' }));

    expect(screen.getByRole('checkbox', { name: /66. Plus One/ })).not.toBeChecked();
    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toContain(
        'material-leetcode-problem-solving',
      );
      expect(window.localStorage.getItem(storageKey)).not.toContain('problem-plus-one');
    });
  });

  it('does not present the whole topic as complete after only theory is reviewed', async () => {
    grantAlgorithmsInTestSession();
    const { router } = renderRoute('/algorithms/arrays-and-lists');

    fireEvent.click(await screen.findByRole('checkbox', { name: 'Theory reviewed' }));
    fireEvent.click(screen.getByRole('link', { name: /Back to Algorithms roadmap/ }));

    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap');
    });
    expect(screen.getByRole('link', { name: /Arrays & Lists/ })).toHaveAccessibleName(
      /Topic not completed/,
    );
  });

  it('marks Arrays & Lists complete on the roadmap after every required checkpoint', async () => {
    grantAlgorithmsInTestSession();
    window.localStorage.setItem(
      storageKey,
      JSON.stringify([
        'material-array-list',
        ...Array.from({ length: 16 }, (_, index) =>
          index === 15 ? 'api-only-checkpoint' : `problem-fixture-${String(index + 1)}`,
        ),
        'quiz-fixture-1',
        'quiz-fixture-2',
        'quiz-fixture-3',
        'quiz-fixture-4',
        'resource-1',
      ]),
    );
    const { router } = renderRoute('/algorithms/arrays-and-lists');

    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).toContain('material-array-list:complete');
    });

    fireEvent.click(screen.getByRole('link', { name: /Back to Algorithms roadmap/ }));
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap');
    });
    expect(screen.getByRole('link', { name: /Arrays & Lists/ })).toHaveAccessibleName(
      /Topic completed/,
    );

    fireEvent.click(screen.getByRole('link', { name: /Topic completed.*Arrays & Lists/ }));
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/learn/algorithms/topics/arrays-and-lists');
    });

    fireEvent.click(await screen.findByRole('checkbox', { name: 'Theory reviewed' }));
    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).not.toContain('material-array-list:complete');
    });

    fireEvent.click(screen.getByRole('link', { name: /Back to Algorithms roadmap/ }));
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap');
    });
    expect(screen.getByRole('link', { name: /Arrays & Lists/ })).toHaveAccessibleName(
      /Topic not completed/,
    );
    expect(screen.getByRole('checkbox', { name: 'Arrays & Lists from API' })).not.toBeChecked();
  });

  it('opens the curriculum dialog with unique labels and no duplicate page outline', () => {
    renderRoute('/algorithms/arrays-and-lists');

    const curriculumButton = screen.getByRole('button', { name: 'Curriculum' });
    fireEvent.click(curriculumButton);

    const dialog = screen.getByRole('dialog', { name: 'Algorithms curriculum' });
    expect(dialog).toBeVisible();
    expect(document.body).toHaveClass('dialog-open');
    expect(document.querySelectorAll('#sidebar-curriculum-foundations-title')).toHaveLength(1);
    expect(document.querySelectorAll('#dialog-curriculum-foundations-title')).toHaveLength(1);
    expect(
      within(dialog).queryByRole('navigation', { name: 'On this page' }),
    ).not.toBeInTheDocument();
  });

  it('moves focus from the article outline to the selected section', async () => {
    renderRoute('/algorithms/arrays-and-lists');

    const articleOutline = screen.getByRole('navigation', { name: 'On this page' });
    fireEvent.click(
      within(articleOutline).getByRole('link', { name: 'Solve the selected problems' }),
    );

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

  it('requests the local API and renders its API-only checkpoint', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], anonymousSession);
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify(previewContent), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/algorithms/arrays-and-lists');

    expect(screen.getByRole('heading', { name: 'Loading Arrays & Lists' })).toBeInTheDocument();
    await screen.findByRole('heading', { name: 'Arrays & Lists' });
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/preview/tracks/algorithms/topics/arrays-and-lists',
    );

    fireEvent.click(screen.getByRole('checkbox', { name: '238. Product of Array Except Self' }));
    fireEvent.click(screen.getByRole('checkbox', { name: 'Extra resource 1' }));
    expect(screen.getByText(/2\/22 required/)).toBeInTheDocument();
    expect(window.localStorage.getItem(storageKey)).toContain('api-only-checkpoint');
    expect(window.localStorage.getItem(storageKey)).toContain('resource-1');

    const confirmReset = vi.spyOn(window, 'confirm').mockReturnValue(false);
    fireEvent.click(screen.getByRole('button', { name: 'Reset topic' }));
    expect(
      screen.getByRole('checkbox', { name: '238. Product of Array Except Self' }),
    ).toBeChecked();

    confirmReset.mockReturnValue(true);
    fireEvent.click(screen.getByRole('button', { name: 'Reset topic' }));
    await waitFor(() => {
      expect(window.localStorage.getItem(storageKey)).not.toContain('api-only-checkpoint');
      expect(window.localStorage.getItem(storageKey)).not.toContain('resource-1');
    });
  });

  it('shows an empty roadmap when an active learner has no track grants', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], []);

    renderRoute('/roadmap');

    expect(
      screen.getByRole('heading', { name: 'Your roadmap is being prepared' }),
    ).toBeInTheDocument();
    expect(screen.getByText(/has not granted a preparation track yet/)).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Your roadmap is being prepared' })).toHaveFocus();
    expect(screen.queryByText('Maps from API')).not.toBeInTheDocument();
  });

  it('loads every active learner granted track in the backend order', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    window.localStorage.setItem(storageKey, JSON.stringify(['material-array-list:complete']));
    const learnerTracks = {
      tracks: [
        {
          key: 'algorithms',
          title: 'Algorithms',
          topics: [
            {
              key: 'foundations',
              title: 'Foundations',
              summary: 'Begin with reusable interview foundations.',
              position: 1,
              kind: 'SECTION',
              children: [
                {
                  key: 'complexity-foundations',
                  title: 'Complexity foundations',
                  summary: 'A nested section for heading semantics.',
                  position: 1,
                  kind: 'SECTION',
                  children: [
                    {
                      key: 'arrays-and-lists',
                      title: 'Granted Arrays & Lists',
                      summary: 'Visible through the learner grant.',
                      position: 1,
                      kind: 'MATERIAL',
                      children: [],
                    },
                  ],
                },
              ],
            },
          ],
        },
        {
          key: 'java-backend',
          title: 'Java Backend',
          topics: [
            {
              key: 'jvm-memory',
              title: 'JVM Memory',
              summary: 'A Java topic visible through the learner grant.',
              position: 1,
              kind: 'MATERIAL',
              children: [],
            },
          ],
        },
      ],
    };
    const fetchMock = vi.fn(() => Promise.resolve(jsonResponse(learnerTracks)));
    vi.stubGlobal('fetch', fetchMock);

    const { router } = renderRoute('/roadmap');

    expect(screen.getByText('Loading your roadmap…')).toBeInTheDocument();
    const foundations = await screen.findByRole('heading', { level: 3, name: 'Foundations' });
    expect(screen.queryByRole('checkbox', { name: 'Foundations' })).not.toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 4, name: 'Complexity foundations' }),
    ).toBeInTheDocument();
    expect(await screen.findByText('Granted Arrays & Lists')).toBeInTheDocument();
    expect(screen.getByText('Visible through the learner grant.')).toBeInTheDocument();
    expect(
      screen.getByRole('link', { name: /Topic completed\. Granted Arrays & Lists/ }),
    ).toHaveAttribute('href', '/learn/algorithms/topics/arrays-and-lists');
    expect(foundations.closest('.roadmap-topic-section')).toContainElement(
      screen.getByRole('link', { name: /Topic completed\. Granted Arrays & Lists/ }),
    );
    expect(screen.getByText('JVM Memory')).toBeInTheDocument();
    expect(
      screen.getByText(/A Java topic visible through the learner grant\./),
    ).toBeInTheDocument();
    expect(
      screen.getAllByRole('heading', { level: 2 }).map((heading) => heading.textContent),
    ).toEqual(['Algorithms', 'Java Backend']);
    expect(screen.getByRole('heading', { name: 'Interview Roadmap' })).toHaveFocus();
    expect(document.querySelector('#algorithms')).toHaveAccessibleName('Algorithms');
    expect(screen.queryByText('Maps from API')).not.toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/learn/tracks', {
      credentials: 'same-origin',
    });
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/public/tracks');

    await router.navigate('/roadmap#algorithms');
    await waitFor(() => {
      expect(document.querySelector('#algorithms')).toHaveFocus();
    });
  });

  it('explains when a granted track has no released topics', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({
          tracks: [{ key: 'system-design', title: 'System Design', topics: [] }],
        }),
      ),
    );

    renderRoute('/roadmap');

    expect(await screen.findByRole('heading', { name: 'System Design' })).toBeInTheDocument();
    expect(screen.getByText('No topics released yet')).toBeInTheDocument();
  });

  it('retries the learner tracks API after a server failure', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({}, 503))
      .mockImplementation(() => Promise.resolve(jsonResponse({ tracks: [] })));
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/roadmap');

    await screen.findByRole('heading', { name: 'Roadmap unavailable' });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(
      await screen.findByRole('heading', { name: 'Your roadmap is being prepared' }),
    ).toBeInTheDocument();
    expect(
      fetchMock.mock.calls.filter(([input]) => input === '/api/v1/learn/tracks').length,
    ).toBeGreaterThanOrEqual(2);
  });

  it('does not show a previous learner cached roadmap to the next learner', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(
      ['tracks', 'mine', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'],
      [{ key: 'private-a', title: 'User A private track', topics: [] }],
    );
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({ tracks: [] })));

    renderRoute('/roadmap');

    expect(screen.queryByText('User A private track')).not.toBeInTheDocument();
    expect(
      await screen.findByRole('heading', { name: 'Your roadmap is being prepared' }),
    ).toBeInTheDocument();
  });

  it('refreshes the session when the learner endpoint denies stale access', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const suspendedSession = { ...activeSession, status: 'SUSPENDED' };
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) =>
        Promise.resolve(
          input === '/api/v1/learn/tracks' ? jsonResponse({}, 403) : jsonResponse(suspendedSession),
        ),
      ),
    );

    renderRoute('/roadmap');

    expect(await screen.findByText('Refreshing access…')).toBeInTheDocument();
    expect(
      await screen.findByRole('heading', {
        name: 'This account cannot access the learning area.',
      }),
    ).toBeInTheDocument();
  });

  it('loads granted topic content from the protected learner API', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(previewContent));
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    expect(await screen.findByRole('heading', { name: 'Arrays & Lists' })).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/learn/tracks/algorithms/topics/arrays-and-lists',
      { credentials: 'same-origin' },
    );
    expect(screen.getByRole('link', { name: /Next topic Map/ })).toHaveAttribute(
      'href',
      '/learn/algorithms/topics/map',
    );
  });

  it('does not reuse protected topic content cached for another learner', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(
      ['learner-content', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'algorithms', 'arrays-and-lists'],
      { ...previewContent, article: { ...previewContent.article, title: 'User A private topic' } },
    );
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse(previewContent)));

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    expect(screen.queryByText('User A private topic')).not.toBeInTheDocument();
    expect(await screen.findByRole('heading', { name: 'Arrays & Lists' })).toBeInTheDocument();
  });

  it('shows a non-retriable roadmap message when a protected topic is not granted', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({}, 404)));

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    const errorHeading = await screen.findByRole('heading', {
      name: 'Arrays & Lists unavailable',
    });
    await waitFor(() => {
      expect(errorHeading).toHaveFocus();
    });
    expect(screen.getByText('This topic is not available in your roadmap.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Return to your roadmap' })).toHaveAttribute(
      'href',
      '/roadmap',
    );
    expect(screen.queryByRole('button', { name: 'Try again' })).not.toBeInTheDocument();
  });

  it('treats malformed protected topic content as a retriable error', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({ article: null })));

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    expect(
      await screen.findByRole('heading', { name: 'Arrays & Lists unavailable' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });

  it('retries protected topic content after a server failure', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({}, 503))
      .mockResolvedValueOnce(jsonResponse(previewContent));
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    await screen.findByRole('heading', { name: 'Arrays & Lists unavailable' });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByRole('heading', { name: 'Arrays & Lists' })).toBeInTheDocument();
    expect(
      fetchMock.mock.calls.filter(
        ([input]) => input === '/api/v1/learn/tracks/algorithms/topics/arrays-and-lists',
      ),
    ).toHaveLength(2);
  });

  it('refreshes session state when protected topic access becomes forbidden', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const suspendedSession = { ...activeSession, status: 'SUSPENDED' };
    const fetchMock = vi.fn((input: string) =>
      Promise.resolve(
        input === '/api/v1/learn/tracks/algorithms/topics/arrays-and-lists'
          ? jsonResponse({}, 403)
          : jsonResponse(suspendedSession),
      ),
    );
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    expect(
      await screen.findByRole('heading', {
        name: 'This account cannot access the learning area.',
      }),
    ).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/session', {
      credentials: 'same-origin',
    });
  });

  it('redirects anonymous visitors away from protected topic routes', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], anonymousSession);

    const { router } = renderRoute('/learn/algorithms/topics/arrays-and-lists');

    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/login');
    });
  });

  it('focuses a retriable error when protected-route session lookup fails', async () => {
    queryClient.clear();
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({}, 503)));

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    const heading = await screen.findByRole('heading', { name: 'Topic access unavailable' });
    await waitFor(() => {
      expect(heading).toHaveFocus();
    });
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });

  it('shows a retriable error when the local API fails', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], anonymousSession);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(new Response('', { status: 500 }))
      .mockResolvedValueOnce(
        new Response(JSON.stringify(previewContent), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/algorithms/arrays-and-lists');

    await screen.findByRole('heading', { name: 'Arrays & Lists unavailable' });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    await screen.findByRole('heading', { name: 'Arrays & Lists' });
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });
});
