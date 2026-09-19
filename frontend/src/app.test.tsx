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
    checkpointKey: 'material-array-list',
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
    checkpointKey: 'material-leetcode-problem-solving',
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
    checkpointKey: 'material-map',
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

const arraysRequiredCheckpointKeys = [
  previewContent.article.checkpointKey,
  ...previewContent.problems
    .filter((problem) => problem.requirement === 'REQUIRED')
    .map((problem) => problem.id),
  ...previewContent.quiz.questions.map((question) => question.id),
  ...previewContent.resources
    .filter(
      (resource) => resource.requirement === 'REQUIRED' && resource.completionPolicy === 'MANUAL',
    )
    .map((resource) => resource.id),
];

function topicProgress(
  completedCheckpointKeys: readonly string[] = [],
  requiredCheckpointKeys: readonly string[] = arraysRequiredCheckpointKeys,
) {
  return { completedCheckpointKeys, requiredCheckpointKeys };
}

function cacheTopicProgress(
  topicKey = 'arrays-and-lists',
  completedCheckpointKeys: readonly string[] = [],
  requiredCheckpointKeys: readonly string[] = arraysRequiredCheckpointKeys,
) {
  queryClient.setQueryData(
    ['topic-progress', activeSession.userId, 'algorithms', topicKey],
    topicProgress(completedCheckpointKeys, requiredCheckpointKeys),
  );
}

type TestTrackProgress = {
  readonly trackKey: string;
  readonly completedTopics: number;
  readonly totalTopics: number;
  readonly topics?: readonly {
    readonly topicKey: string;
    readonly state: 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED';
  }[];
};

function progressSummary(tracks: readonly TestTrackProgress[] = []) {
  const normalizedTracks = tracks.map((track) => ({
    ...track,
    topics:
      track.topics ??
      Array.from({ length: track.totalTopics }, (_, index) => ({
        topicKey: `${track.trackKey}-topic-${String(index + 1)}`,
        state: index < track.completedTopics ? ('COMPLETED' as const) : ('NOT_STARTED' as const),
      })),
  }));
  return {
    completedTopics: normalizedTracks.reduce((total, track) => total + track.completedTopics, 0),
    totalTopics: normalizedTracks.reduce((total, track) => total + track.totalTopics, 0),
    tracks: normalizedTracks,
  };
}

function cacheProgressSummary(tracks: readonly TestTrackProgress[]) {
  queryClient.setQueryData(['progress-summary', activeSession.userId], progressSummary(tracks));
}

function cacheRoadmapGraph(
  edges: readonly { readonly fromTrackKey: string; readonly toTrackKey: string }[] = [],
) {
  const incoming = new Set(edges.map(({ toTrackKey }) => toTrackKey));
  const outgoing = new Set(edges.map(({ fromTrackKey }) => fromTrackKey));
  const keys = new Set(edges.flatMap(({ fromTrackKey, toTrackKey }) => [fromTrackKey, toTrackKey]));
  queryClient.setQueryData(['roadmap-graph', activeSession.userId], {
    edges,
    startTrackKeys: [...keys].filter((key) => !incoming.has(key)),
    endTrackKeys: [...keys].filter((key) => !outgoing.has(key)),
  });
}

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
          availability: 'ACTIVE',
          children: [],
        },
        {
          key: 'map',
          title: 'Maps from API',
          summary: 'A second topic returned by the public catalogue.',
          position: 3,
          kind: 'MATERIAL',
          availability: 'ACTIVE',
          children: [],
        },
        {
          key: 'arrays-and-lists',
          title: 'Arrays & Lists from API',
          summary: 'A topic summary returned by the public catalogue.',
          position: 2,
          kind: 'MATERIAL',
          availability: 'ACTIVE',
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
  cacheRoadmapGraph();
  cacheProgressSummary([{ trackKey: 'algorithms', completedTopics: 0, totalTopics: 2 }]);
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
            input === '/api/v1/learn/roadmap'
              ? { edges: [] }
              : input === '/api/v1/learn/progress'
                ? progressSummary()
                : input.includes('/progress')
                  ? topicProgress()
                  : input === '/api/v1/public/tracks' || input === '/api/v1/learn/tracks'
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
        name: /a focused community for practical career growth/i,
      }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 2, name: 'Frequently asked questions' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 3, name: 'Local connections' }),
    ).toBeInTheDocument();
    expect(screen.getByText('Does it cost anything to join?')).toBeInTheDocument();
    expect(screen.getByText('Who is welcome?')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Join the Community' })).toHaveAttribute(
      'href',
      'https://forms.gle/RgAGoMB6h6xy8tnX6',
    );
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
    expect(screen.getByText(/2\/2 required/)).toBeInTheDocument();
    expect(window.localStorage.getItem(storageKey)).not.toContain('material-map:complete');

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
    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument();
    expect(document.title).toBe('Page not found | Blueprint');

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
      '/roadmap/algorithms',
    );

    cleanup();
    renderRoute('/algorithms/dynamic-programming');
    expect(await screen.findByRole('link', { name: /Next topic Coding Mocks/ })).toHaveAttribute(
      'href',
      '/algorithms/coding-mocks',
    );

    cleanup();
    renderRoute('/algorithms/coding-mocks');
    expect(
      await screen.findByRole('link', { name: /Next topic Algorithms roadmap/ }),
    ).toHaveAttribute('href', '/roadmap/algorithms');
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

  it('disables a roadmap checkbox until failed progress is retried', async () => {
    grantAlgorithmsInTestSession();
    let arraysProgressRequests = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.includes('/arrays-and-lists/progress')) {
          arraysProgressRequests += 1;
          return Promise.resolve(
            arraysProgressRequests === 1 ? jsonResponse({}, 503) : jsonResponse(topicProgress()),
          );
        }
        if (input.includes('/progress'))
          return Promise.resolve(jsonResponse(topicProgress([], [])));
        return Promise.resolve(jsonResponse(publicTracks));
      }),
    );

    renderRoute('/roadmap/algorithms');

    const checkbox = screen.getByRole('checkbox', { name: 'Arrays & Lists from API' });
    await waitFor(() => {
      expect(checkbox).toBeDisabled();
    });
    const alert = await screen.findByRole('alert');
    fireEvent.click(
      within(alert).getByRole('button', {
        name: 'Try loading Arrays & Lists from API progress again',
      }),
    );
    await waitFor(() => {
      expect(checkbox).toBeEnabled();
      expect(checkbox).toHaveFocus();
    });
    expect(arraysProgressRequests).toBe(2);
  });

  it('keeps and resets server-backed topic completion between roadmap and reader', async () => {
    grantAlgorithmsInTestSession();
    cacheTopicProgress();
    let serverCompleted = false;
    let summaryRequests = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN' }));
      }
      if (input.endsWith('/progress/completion')) {
        serverCompleted = init?.method === 'PUT';
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input.includes('/progress/checkpoints/')) {
        if (init?.method === 'DELETE') serverCompleted = false;
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input === '/api/v1/learn/tracks/algorithms/topics/arrays-and-lists') {
        return Promise.resolve(jsonResponse(previewContent));
      }
      if (input === '/api/v1/learn/progress') {
        summaryRequests += 1;
        return Promise.resolve(
          jsonResponse(
            progressSummary([
              {
                trackKey: 'algorithms',
                completedTopics: serverCompleted ? 1 : 0,
                totalTopics: 2,
              },
            ]),
          ),
        );
      }
      if (input.endsWith('/progress')) {
        const completed = serverCompleted ? arraysRequiredCheckpointKeys : [];
        return Promise.resolve(jsonResponse(topicProgress(completed)));
      }
      return Promise.resolve(jsonResponse(publicTracks));
    });
    vi.stubGlobal('fetch', fetchMock);
    const { router } = renderRoute('/roadmap/algorithms');

    const topicCheckbox = screen.getByRole('checkbox', { name: 'Arrays & Lists from API' });
    expect(topicCheckbox).not.toBeChecked();

    fireEvent.click(topicCheckbox);

    await waitFor(() => {
      expect(topicCheckbox).toBeChecked();
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/learn/tracks/algorithms/topics/arrays-and-lists/progress/completion',
        expect.objectContaining({ method: 'PUT' }),
      );
    });
    await waitFor(() => {
      expect(summaryRequests).toBeGreaterThanOrEqual(1);
      expect(screen.getByRole('progressbar', { name: 'Track progress' })).toHaveAttribute(
        'value',
        '1',
      );
    });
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
      expect(router.state.location.pathname).toBe('/roadmap/algorithms');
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
      expect(screen.getByRole('checkbox', { name: 'Theory reviewed' })).not.toBeChecked();
    });

    fireEvent.click(screen.getByRole('link', { name: /Back to Algorithms roadmap/ }));
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap/algorithms');
    });
    expect(screen.getByRole('checkbox', { name: 'Arrays & Lists from API' })).not.toBeChecked();
  });

  it('waits for every reset request before reconciling a partial failure', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    cacheTopicProgress('arrays-and-lists', ['material-array-list', 'problem-fixture-1']);
    queryClient.setQueryData(
      ['learner-content', activeSession.userId, 'algorithms', 'arrays-and-lists'],
      previewContent,
    );
    let resolveSlowDelete: ((response: Response) => void) | undefined;
    let progressReads = 0;
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN' }));
      }
      if (input.endsWith('/checkpoints/material-array-list')) {
        return Promise.resolve(jsonResponse({}, 503));
      }
      if (input.endsWith('/checkpoints/problem-fixture-1')) {
        return new Promise<Response>((resolve) => {
          resolveSlowDelete = resolve;
        });
      }
      if (input.includes('/checkpoints/'))
        return Promise.resolve(new Response(null, { status: 204 }));
      if (input.endsWith('/progress')) {
        progressReads += 1;
        return Promise.resolve(
          jsonResponse(topicProgress(['material-array-list', 'problem-fixture-1'])),
        );
      }
      return Promise.resolve(jsonResponse(previewContent));
    });
    vi.stubGlobal('fetch', fetchMock);
    vi.spyOn(window, 'confirm').mockReturnValue(true);

    renderRoute('/learn/algorithms/topics/arrays-and-lists');
    fireEvent.click(await screen.findByRole('button', { name: 'Reset topic' }));
    await waitFor(() => {
      expect(resolveSlowDelete).toBeDefined();
    });
    expect(progressReads).toBe(0);

    resolveSlowDelete?.(new Response(null, { status: 204 }));
    await waitFor(() => {
      expect(progressReads).toBe(1);
    });
    expect(screen.getByRole('checkbox', { name: 'Theory reviewed' })).toBeChecked();
    expect(screen.getByText('Progress could not be saved. Try the checkbox again.')).toBeVisible();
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
      expect(router.state.location.pathname).toBe('/roadmap/algorithms');
    });
    expect(screen.getByRole('link', { name: /Arrays & Lists/ })).toHaveAccessibleName(
      /Topic not completed/,
    );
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
    expect(
      within(dialog).getByRole('heading', { name: 'Arrays, Strings and Hashing' }),
    ).toBeVisible();
    expect(within(dialog).getByText('Two Pointers — Coming soon')).toBeVisible();
    expect(within(dialog).getByText('Binary Search — Coming soon')).toBeVisible();
    expect(within(dialog).queryByText('Heap (Priority Queue)')).not.toBeInTheDocument();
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

    expect(screen.getByRole('heading', { name: 'Loading Arrays & Lists…' })).toBeInTheDocument();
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

    expect(screen.getByRole('heading', { name: 'No tracks yet' })).toBeInTheDocument();
    expect(screen.getByText('Your assigned tracks will appear here.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'No tracks yet' })).toHaveFocus();
    expect(document.title).toBe('Preparation Track | Blueprint');
    expect(screen.queryByText('Maps from API')).not.toBeInTheDocument();
  });

  it('renders the preparation sequence with Behavioral and CV converging into Job Search', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(
      ['tracks', 'mine', activeSession.userId],
      [
        { key: 'algorithms', title: 'Algorithms', topics: [] },
        { key: 'system-design', title: 'System Design', topics: [] },
        { key: 'behavioral', title: 'Behavioral', topics: [] },
        { key: 'cv', title: 'CV', topics: [] },
        { key: 'job-search', title: 'Job Search', topics: [] },
      ],
    );
    cacheProgressSummary([
      { trackKey: 'algorithms', completedTopics: 0, totalTopics: 0 },
      { trackKey: 'system-design', completedTopics: 0, totalTopics: 0 },
      { trackKey: 'behavioral', completedTopics: 0, totalTopics: 0 },
      { trackKey: 'cv', completedTopics: 0, totalTopics: 0 },
      { trackKey: 'job-search', completedTopics: 0, totalTopics: 0 },
    ]);
    cacheRoadmapGraph([
      { fromTrackKey: 'algorithms', toTrackKey: 'system-design' },
      { fromTrackKey: 'system-design', toTrackKey: 'behavioral' },
      { fromTrackKey: 'system-design', toTrackKey: 'cv' },
      { fromTrackKey: 'behavioral', toTrackKey: 'job-search' },
      { fromTrackKey: 'cv', toTrackKey: 'job-search' },
    ]);

    renderRoute('/roadmap');

    const pageHeading = screen.getByRole('heading', { name: 'Your roadmap' });
    const hero = pageHeading.closest('section');
    if (hero === null) throw new Error('Expected the roadmap hero to exist');
    expect(within(hero).getByText('Preparation')).toBeVisible();
    expect(
      within(screen.getByRole('contentinfo')).getByText("A project by Coder Doesn't Know."),
    ).toBeVisible();
    expect(screen.getByText('No topics available yet.')).toBeVisible();
    expect(screen.queryByText('Recommended path')).not.toBeInTheDocument();
    const path = screen.getByRole('navigation', { name: 'Your preparation path' });
    expect(within(path).getByText('Leads to Algorithms')).toBeInTheDocument();
    expect(within(path).getByText('Reached from Job Search')).toBeInTheDocument();
    expect(
      within(path)
        .getAllByRole('link')
        .map((link) => link.getAttribute('href')),
    ).toEqual([
      '/roadmap/algorithms',
      '/roadmap/system-design',
      '/roadmap/behavioral',
      '/roadmap/cv',
      '/roadmap/job-search',
    ]);
    const parallelGroup = screen.getByText('Parallel preparation').closest('div');
    if (parallelGroup === null) throw new Error('Expected the parallel track group to exist');
    expect(within(parallelGroup).getByRole('link', { name: /^Behavioral / })).toBeInTheDocument();
    expect(within(parallelGroup).getByRole('link', { name: /^CV / })).toBeInTheDocument();
    expect(
      within(within(path).getByRole('link', { name: /^Behavioral / })).getByText(
        'After System Design',
      ),
    ).toBeVisible();
    expect(
      within(within(path).getByRole('link', { name: /^Job Search / })).getByText(
        'After Behavioral and CV',
      ),
    ).toBeVisible();
    for (const edge of [
      'algorithms->system-design',
      'system-design->behavioral',
      'system-design->cv',
      'behavioral->job-search',
      'cv->job-search',
    ]) {
      expect(document.querySelector(`[data-edge="${edge}"]`)).toBeInTheDocument();
    }
    for (const link of within(path).getAllByRole('link')) {
      expect(within(link).getByText('No topics yet')).toBeInTheDocument();
    }
  });

  it('renders an asymmetric backend graph with independent and uneven-depth tracks', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const tracks = [
      { key: 'algorithms', title: 'Algorithms', topics: [] },
      { key: 'system-design', title: 'System Design', topics: [] },
      { key: 'behavioral', title: 'Behavioral', topics: [] },
      { key: 'cv', title: 'CV', topics: [] },
      { key: 'job-search', title: 'Job Search', topics: [] },
    ];
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], tracks);
    cacheProgressSummary(
      tracks.map((track) => ({ trackKey: track.key, completedTopics: 0, totalTopics: 0 })),
    );
    cacheRoadmapGraph([
      { fromTrackKey: 'algorithms', toTrackKey: 'behavioral' },
      { fromTrackKey: 'behavioral', toTrackKey: 'job-search' },
      { fromTrackKey: 'system-design', toTrackKey: 'job-search' },
    ]);

    renderRoute('/roadmap');

    const path = screen.getByRole('navigation', { name: 'Your preparation path' });
    expect(
      within(path)
        .getAllByRole('link')
        .map((link) => link.getAttribute('href')),
    ).toEqual([
      '/roadmap/algorithms',
      '/roadmap/system-design',
      '/roadmap/cv',
      '/roadmap/behavioral',
      '/roadmap/job-search',
    ]);
    expect(
      within(within(path).getByRole('link', { name: /^CV / })).queryByText(/^After /),
    ).not.toBeInTheDocument();
    expect(
      within(within(path).getByRole('link', { name: /^Behavioral / })).getByText(
        'After Algorithms',
      ),
    ).toBeVisible();
    expect(
      within(within(path).getByRole('link', { name: /^Job Search / })).getByText(
        'After System Design and Behavioral',
      ),
    ).toBeVisible();
    expect(document.querySelectorAll('[data-edge]')).toHaveLength(0);
  });

  it('does not reveal ungranted tracks and handles an unavailable track route', () => {
    grantAlgorithmsInTestSession();

    const { unmount } = renderRoute('/roadmap');
    expect(screen.getByRole('link', { name: /^Algorithms / })).toBeInTheDocument();
    expect(screen.queryByText('System Design')).not.toBeInTheDocument();
    expect(screen.queryByText('Behavioral')).not.toBeInTheDocument();
    expect(screen.queryByText('CV')).not.toBeInTheDocument();
    expect(screen.queryByText('Job Search')).not.toBeInTheDocument();

    unmount();
    renderRoute('/roadmap/system-design');
    expect(screen.getByRole('heading', { name: 'Track unavailable' })).toHaveFocus();
    expect(screen.getByText('This track is not available to your account.')).toBeVisible();
  });

  it('continues an in-progress topic before the first not-started topic', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
    cacheRoadmapGraph();
    cacheProgressSummary([
      {
        trackKey: 'algorithms',
        completedTopics: 1,
        totalTopics: 3,
        topics: [
          { topicKey: 'leetcode-problem-solving', state: 'NOT_STARTED' },
          { topicKey: 'map', state: 'IN_PROGRESS' },
          { topicKey: 'arrays-and-lists', state: 'COMPLETED' },
        ],
      },
    ]);

    renderRoute('/roadmap');

    expect(
      screen.getByRole('link', { name: /Continue learning Maps from API Algorithms/ }),
    ).toHaveAttribute('href', '/learn/algorithms/topics/map');
    const algorithms = screen.getByRole('link', { name: /^Algorithms / });
    expect(within(algorithms).getByText('In progress')).toBeVisible();
    expect(within(algorithms).getByText('33%')).toBeVisible();
  });

  it('labels a partially completed track as in progress', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
    cacheRoadmapGraph();
    cacheProgressSummary([
      {
        trackKey: 'algorithms',
        completedTopics: 1,
        totalTopics: 2,
        topics: [
          { topicKey: 'arrays-and-lists', state: 'COMPLETED' },
          { topicKey: 'map', state: 'NOT_STARTED' },
        ],
      },
    ]);

    renderRoute('/roadmap');

    const algorithms = screen.getByRole('link', { name: /^Algorithms / });
    expect(within(algorithms).getByText('In progress')).toBeVisible();
    expect(within(algorithms).getByText('50%')).toBeVisible();
  });

  it('treats a topic missing from a stale progress snapshot as not started', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
    cacheRoadmapGraph();
    cacheProgressSummary([
      {
        trackKey: 'algorithms',
        completedTopics: 1,
        totalTopics: 1,
        topics: [{ topicKey: 'arrays-and-lists', state: 'COMPLETED' }],
      },
    ]);

    renderRoute('/roadmap');

    expect(
      screen.getByRole('link', {
        name: /Continue learning How to Solve LeetCode Problems Effectively Algorithms/,
      }),
    ).toHaveAttribute('href', '/learn/algorithms/topics/leetcode-problem-solving');
    expect(screen.queryByText('All available topics are complete.')).not.toBeInTheDocument();
  });

  it('shows completion instead of a continuation when every active topic is complete', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
    cacheRoadmapGraph();
    cacheProgressSummary([
      {
        trackKey: 'algorithms',
        completedTopics: 3,
        totalTopics: 3,
        topics: [
          { topicKey: 'leetcode-problem-solving', state: 'COMPLETED' },
          { topicKey: 'map', state: 'COMPLETED' },
          { topicKey: 'arrays-and-lists', state: 'COMPLETED' },
        ],
      },
    ]);

    renderRoute('/roadmap');

    expect(screen.getByText('All available topics are complete.')).toBeVisible();
    expect(screen.queryByText('Continue learning')).not.toBeInTheDocument();
  });

  it('opens the first unfinished track section after progress loads', async () => {
    const arraysTopic = publicTracks.tracks[0]?.topics.find(
      (topic) => topic.key === 'arrays-and-lists',
    );
    const mapTopic = publicTracks.tracks[0]?.topics.find((topic) => topic.key === 'map');
    if (arraysTopic === undefined || mapTopic === undefined) {
      throw new Error('Expected algorithm topic fixtures');
    }
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(
      ['tracks', 'mine', activeSession.userId],
      [
        {
          key: 'algorithms',
          title: 'Algorithms',
          topics: [
            {
              key: 'completed-section',
              title: 'Completed section',
              summary: 'Already reviewed material.',
              position: 1,
              kind: 'SECTION',
              availability: 'ACTIVE',
              children: [arraysTopic],
            },
            {
              key: 'next-section',
              title: 'Next section',
              summary: 'The next material to study.',
              position: 2,
              kind: 'SECTION',
              availability: 'ACTIVE',
              children: [
                mapTopic,
                {
                  key: 'future-topic',
                  title: 'Future topic',
                  summary: 'Planned material.',
                  position: 2,
                  kind: 'MATERIAL',
                  availability: 'COMING_SOON',
                  children: [],
                },
              ],
            },
          ],
        },
      ],
    );
    cacheTopicProgress('arrays-and-lists', arraysRequiredCheckpointKeys);
    cacheTopicProgress('map', [], ['material-map']);
    cacheRoadmapGraph();
    let resolveProgress: ((response: Response) => void) | undefined;
    const progressResponse = new Promise<Response>((resolve) => {
      resolveProgress = resolve;
    });
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/learn/progress') return progressResponse;
        if (input === '/api/v1/learn/tracks') {
          return Promise.resolve(
            jsonResponse({
              tracks: queryClient.getQueryData(['tracks', 'mine', activeSession.userId]),
            }),
          );
        }
        return Promise.resolve(jsonResponse({}));
      }),
    );

    renderRoute('/roadmap/algorithms');

    const completedDetails = screen
      .getByRole('heading', { name: 'Completed section' })
      .closest('details');
    const nextDetails = screen.getByRole('heading', { name: 'Next section' }).closest('details');
    expect(completedDetails).toHaveAttribute('open');
    expect(nextDetails).not.toHaveAttribute('open');
    expect(screen.queryByText('0/1 topic complete')).not.toBeInTheDocument();
    expect(completedDetails?.querySelector('summary')).toHaveTextContent('1 topic');
    expect(nextDetails?.querySelector('summary')).toHaveTextContent('1 topic · 1 coming soon');
    const initiallyFocusedTopic = screen.getByRole('link', {
      name: /Arrays & Lists from API/,
    });
    initiallyFocusedTopic.focus();
    expect(initiallyFocusedTopic).toHaveFocus();

    if (resolveProgress === undefined) throw new Error('Expected a deferred progress request');
    resolveProgress(
      jsonResponse(
        progressSummary([
          {
            trackKey: 'algorithms',
            completedTopics: 1,
            totalTopics: 2,
            topics: [
              { topicKey: 'arrays-and-lists', state: 'COMPLETED' },
              { topicKey: 'map', state: 'NOT_STARTED' },
            ],
          },
        ]),
      ),
    );

    await waitFor(() => {
      expect(
        screen.getByRole('heading', { name: 'Completed section' }).closest('details'),
      ).toHaveAttribute('open');
      expect(
        screen.getByRole('heading', { name: 'Next section' }).closest('details'),
      ).toHaveAttribute('open');
    });
    expect(initiallyFocusedTopic).toHaveFocus();
    expect(
      screen.getByRole('heading', { name: 'Completed section' }).closest('summary'),
    ).toHaveTextContent('1/1 topic complete');
    expect(
      screen.getByRole('heading', { name: 'Next section' }).closest('summary'),
    ).toHaveTextContent('0/1 topic complete · 1 coming soon');
    expect(
      screen.getByRole('heading', { name: 'Next section' }).closest('summary'),
    ).toHaveAccessibleName(/Next section.*0\/1 topic complete.*1 coming soon/);

    const completedSummary = screen
      .getByRole('heading', { name: 'Completed section' })
      .closest('summary');
    if (completedSummary === null) throw new Error('Expected a section summary');
    fireEvent.click(completedSummary);
    expect(
      screen.getByRole('heading', { name: 'Completed section' }).closest('details'),
    ).not.toHaveAttribute('open');
  });

  it('shows granted tracks in the overview and opens one track at a time', async () => {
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
              availability: 'ACTIVE',
              children: [
                {
                  key: 'complexity-foundations',
                  title: 'Complexity foundations',
                  summary: 'A nested section for heading semantics.',
                  position: 1,
                  kind: 'SECTION',
                  availability: 'ACTIVE',
                  children: [
                    {
                      key: 'arrays-and-lists',
                      title: 'Granted Arrays & Lists',
                      summary: 'Visible through the learner grant.',
                      position: 1,
                      kind: 'MATERIAL',
                      availability: 'ACTIVE',
                      children: [],
                    },
                    {
                      key: 'two-pointers',
                      title: 'Two Pointers',
                      summary: 'A planned lesson without released content.',
                      position: 2,
                      kind: 'MATERIAL',
                      availability: 'COMING_SOON',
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
              availability: 'ACTIVE',
              children: [],
            },
          ],
        },
      ],
    };
    cacheTopicProgress('arrays-and-lists', ['material-array-list'], ['material-array-list']);
    cacheProgressSummary([
      {
        trackKey: 'algorithms',
        completedTopics: 1,
        totalTopics: 1,
        topics: [{ topicKey: 'arrays-and-lists', state: 'COMPLETED' }],
      },
      {
        trackKey: 'java-backend',
        completedTopics: 0,
        totalTopics: 1,
        topics: [{ topicKey: 'jvm-memory', state: 'NOT_STARTED' }],
      },
    ]);
    const fetchMock = vi.fn((input: string) =>
      Promise.resolve(
        jsonResponse(input === '/api/v1/learn/roadmap' ? { edges: [] } : learnerTracks),
      ),
    );
    vi.stubGlobal('fetch', fetchMock);

    const { router } = renderRoute('/roadmap');

    expect(screen.getByText('Loading your roadmap…')).toBeInTheDocument();
    const algorithmsLink = await screen.findByRole('link', { name: /^Algorithms / });
    const javaLink = screen.getByRole('link', { name: /^Java Backend / });
    expect(algorithmsLink).toHaveAttribute('href', '/roadmap/algorithms');
    expect(javaLink).toHaveAttribute('href', '/roadmap/java-backend');
    expect(within(algorithmsLink).getByText('1 topic · 1 coming soon')).toBeInTheDocument();
    expect(within(javaLink).getByText('1 topic')).toBeInTheDocument();
    const overallProgress = screen.getByRole('progressbar', { name: 'Overall progress' });
    expect(overallProgress).toHaveAttribute('value', '1');
    expect(overallProgress).toHaveAttribute('max', '2');
    expect(screen.getByText('50%')).toBeVisible();
    expect(screen.getByText('1 of 2 topics completed')).toBeVisible();
    expect(
      screen.getByRole('link', { name: /Continue learning JVM Memory Java Backend/ }),
    ).toHaveAttribute('href', '/learn/java-backend/topics/jvm-memory');
    expect(within(algorithmsLink).getByText('Completed')).toBeVisible();
    expect(within(javaLink).getByText('Not started')).toBeVisible();
    expect(
      within(algorithmsLink).getByRole('progressbar', { name: 'Algorithms progress' }),
    ).toHaveAttribute('value', '1');
    expect(
      within(javaLink).getByRole('progressbar', { name: 'Java Backend progress' }),
    ).toHaveAttribute('value', '0');
    expect(screen.queryByText('Granted Arrays & Lists')).not.toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Your roadmap' })).toHaveFocus();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/learn/tracks', {
      credentials: 'same-origin',
    });
    expect(fetchMock).not.toHaveBeenCalledWith('/api/v1/public/tracks');

    fireEvent.click(algorithmsLink);
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap/algorithms');
    });
    const foundations = screen.getByRole('heading', { level: 2, name: 'Foundations' });
    expect(screen.queryByRole('checkbox', { name: 'Foundations' })).not.toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 3, name: 'Complexity foundations' }),
    ).toBeInTheDocument();
    expect(await screen.findByText('Granted Arrays & Lists')).toBeInTheDocument();
    const trackProgress = screen.getByRole('progressbar', { name: 'Track progress' });
    expect(trackProgress).toHaveAttribute('value', '1');
    expect(trackProgress).toHaveAttribute('max', '1');
    expect(screen.getByText('100%')).toBeVisible();
    expect(screen.getByText('1 of 1 topic completed')).toBeVisible();
    expect(
      within(screen.getByRole('contentinfo')).getByText("A project by Coder Doesn't Know."),
    ).toBeVisible();
    expect(screen.getByText('Visible through the learner grant.')).toBeInTheDocument();
    expect(
      screen.getByRole('link', { name: /Topic completed\. Granted Arrays & Lists/ }),
    ).toHaveAttribute('href', '/learn/algorithms/topics/arrays-and-lists');
    expect(foundations.closest('.roadmap-topic-section')).toContainElement(
      screen.getByRole('link', { name: /Topic completed\. Granted Arrays & Lists/ }),
    );
    expect(screen.getByText('Two Pointers')).toBeInTheDocument();
    expect(screen.getByText('Coming soon')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Two Pointers/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('checkbox', { name: /Two Pointers/ })).not.toBeInTheDocument();
    expect(screen.queryByText('JVM Memory')).not.toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1, name: 'Algorithms' })).toHaveFocus();
    expect(document.querySelector('#algorithms')).toHaveAccessibleName('Algorithms');
    expect(screen.queryByText('Maps from API')).not.toBeInTheDocument();

    await router.navigate('/roadmap#algorithms');
    await waitFor(() => {
      expect(router.state.location.pathname).toBe('/roadmap/algorithms');
    });

    await router.navigate('/roadmap/java-backend');
    expect(await screen.findByText('JVM Memory')).toBeInTheDocument();
    expect(screen.queryByText('Granted Arrays & Lists')).not.toBeInTheDocument();
    expect(screen.getByRole('progressbar', { name: 'Track progress' })).toHaveAttribute(
      'value',
      '0',
    );
  });

  it('explains when a granted track has no released topics', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    cacheProgressSummary([{ trackKey: 'system-design', completedTopics: 0, totalTopics: 0 }]);
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({
          tracks: [{ key: 'system-design', title: 'System Design', topics: [] }],
        }),
      ),
    );

    renderRoute('/roadmap/system-design');

    expect(await screen.findByRole('heading', { name: 'System Design' })).toBeInTheDocument();
    expect(screen.getByText('No topics yet')).toBeInTheDocument();
    expect(screen.getByText('No topics available yet.')).toBeInTheDocument();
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

    await screen.findByRole('heading', { name: 'Could not load your roadmap' });
    expect(document.title).toBe('Preparation Track | Blueprint');
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByRole('heading', { name: 'No tracks yet' })).toBeInTheDocument();
    expect(
      fetchMock.mock.calls.filter(([input]) => input === '/api/v1/learn/tracks').length,
    ).toBeGreaterThanOrEqual(2);
  });

  it('keeps the roadmap available and retries a failed progress summary', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
    cacheRoadmapGraph();
    let summaryRequests = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/learn/progress') {
          summaryRequests += 1;
          return Promise.resolve(
            summaryRequests === 1
              ? jsonResponse({}, 503)
              : jsonResponse(
                  progressSummary([{ trackKey: 'algorithms', completedTopics: 1, totalTopics: 2 }]),
                ),
          );
        }
        return Promise.resolve(jsonResponse(publicTracks));
      }),
    );

    renderRoute('/roadmap');

    expect(screen.getByRole('link', { name: /^Algorithms / })).toBeVisible();
    const progressAlert = await screen.findByRole('alert');
    expect(within(progressAlert).getByText('Progress unavailable.')).toBeVisible();
    fireEvent.click(within(progressAlert).getByRole('button', { name: 'Try again' }));

    const progress = await screen.findByRole('progressbar', { name: 'Overall progress' });
    expect(progress).toHaveAttribute('value', '1');
    expect(progress).toHaveAttribute('max', '2');
    expect(progress.closest('section')).toHaveFocus();
    expect(summaryRequests).toBe(2);
  });

  it('shows progress loading without blocking track navigation', () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    queryClient.setQueryData(['tracks', 'mine', activeSession.userId], publicTracks.tracks);
    cacheRoadmapGraph();
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/learn/progress') {
          return new Promise(() => undefined);
        }
        return Promise.resolve(jsonResponse(publicTracks));
      }),
    );

    renderRoute('/roadmap');

    expect(screen.getByText('Loading progress…').closest('section')).toHaveAttribute(
      'aria-busy',
      'true',
    );
    expect(screen.getByRole('link', { name: /^Algorithms / })).toBeVisible();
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
    expect(await screen.findByRole('heading', { name: 'No tracks yet' })).toBeInTheDocument();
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
        name: 'Account suspended',
      }),
    ).toBeInTheDocument();
  });

  it('loads granted topic content from the protected learner API', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    cacheTopicProgress();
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

  it('saves an authenticated reader checkpoint with CSRF protection', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    cacheTopicProgress();
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN' }));
      }
      if (input.includes('/progress/checkpoints/')) {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input.endsWith('/progress')) {
        return Promise.resolve(jsonResponse(topicProgress(['material-array-list'])));
      }
      return Promise.resolve(jsonResponse(previewContent));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/learn/algorithms/topics/arrays-and-lists');
    fireEvent.click(await screen.findByRole('checkbox', { name: 'Theory reviewed' }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/learn/tracks/algorithms/topics/arrays-and-lists/progress/checkpoints/material-array-list',
        {
          method: 'PUT',
          credentials: 'same-origin',
          headers: { 'X-CSRF-TOKEN': 'csrf-value' },
        },
      );
    });
  });

  it('refreshes the session when a progress mutation cannot obtain CSRF', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    cacheTopicProgress();
    const suspendedSession = { ...activeSession, status: 'SUSPENDED' };
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/auth/csrf') return Promise.resolve(jsonResponse({}, 401));
      if (input === '/api/v1/auth/session') return Promise.resolve(jsonResponse(suspendedSession));
      if (input.endsWith('/progress')) return Promise.resolve(jsonResponse(topicProgress()));
      return Promise.resolve(jsonResponse(previewContent));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderRoute('/learn/algorithms/topics/arrays-and-lists');
    fireEvent.click(await screen.findByRole('checkbox', { name: 'Theory reviewed' }));

    expect(
      await screen.findByRole('heading', {
        name: 'Account suspended',
      }),
    ).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/session', {
      credentials: 'same-origin',
    });
  });

  it('retries a progress-only load failure', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    let progressRequests = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.endsWith('/progress')) {
          progressRequests += 1;
          return Promise.resolve(
            progressRequests === 1 ? jsonResponse({}, 503) : jsonResponse(topicProgress()),
          );
        }
        return Promise.resolve(jsonResponse(previewContent));
      }),
    );

    renderRoute('/learn/algorithms/topics/arrays-and-lists');
    const errorHeading = await screen.findByRole('heading', { name: 'Arrays & Lists unavailable' });
    await waitFor(() => {
      expect(errorHeading).toHaveFocus();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByRole('heading', { name: 'Arrays & Lists' })).toBeInTheDocument();
    expect(progressRequests).toBe(2);
  });

  it('refreshes the session when progress access becomes forbidden', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    const suspendedSession = { ...activeSession, status: 'SUSPENDED' };
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/auth/session')
          return Promise.resolve(jsonResponse(suspendedSession));
        if (input.endsWith('/progress')) return Promise.resolve(jsonResponse({}, 403));
        return Promise.resolve(jsonResponse(previewContent));
      }),
    );

    renderRoute('/learn/algorithms/topics/arrays-and-lists');

    expect(
      await screen.findByRole('heading', {
        name: 'Account suspended',
      }),
    ).toBeInTheDocument();
  });

  it('does not reuse protected topic content cached for another learner', async () => {
    queryClient.clear();
    queryClient.setQueryData(['session'], activeSession);
    cacheTopicProgress();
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
    expect(screen.getByRole('link', { name: 'Back to your roadmap' })).toHaveAttribute(
      'href',
      '/roadmap/algorithms',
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
    cacheTopicProgress();
    let contentRequests = 0;
    const fetchMock = vi.fn((input: string) => {
      if (input.endsWith('/progress')) return Promise.resolve(jsonResponse(topicProgress()));
      contentRequests += 1;
      return Promise.resolve(
        contentRequests === 1 ? jsonResponse({}, 503) : jsonResponse(previewContent),
      );
    });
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
        name: 'Account suspended',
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
