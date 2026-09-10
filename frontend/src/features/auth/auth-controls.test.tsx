import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { AuthControls } from './auth-controls';

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function renderControls(
  queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } }),
  path = '/',
) {
  const router = createMemoryRouter([{ path: '*', element: <AuthControls /> }], {
    initialEntries: [path],
  });

  return {
    queryClient,
    router,
    ...render(
      <QueryClientProvider client={queryClient}>
        <RouterProvider router={router} />
      </QueryClientProvider>,
    ),
  };
}

async function openAccountMenu() {
  fireEvent.click(await screen.findByLabelText('Account menu'));
}

describe('authentication controls', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('links an anonymous visitor to the login choices', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({
          authenticated: false,
          userId: null,
          status: null,
          administrator: false,
        }),
      ),
    );

    renderControls();

    expect(screen.getByText('Loading…')).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Login' })).toHaveAttribute('href', '/login');
  });

  it('uses the server CSRF contract and clears an authenticated session on logout', async () => {
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/auth/session') {
        return Promise.resolve(
          jsonResponse({
            authenticated: true,
            userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
            status: 'ACTIVE',
            administrator: false,
          }),
        );
      }
      if (input === '/api/v1/learn/tracks') {
        return Promise.resolve(jsonResponse({ tracks: [] }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      return Promise.resolve(new Response(null, { status: 204 }));
    });
    vi.stubGlobal('fetch', fetchMock);

    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    queryClient.setQueryData(['admin', 'users'], [{ email: 'private@example.com' }]);
    queryClient.setQueryData(
      ['tracks', 'mine', '4d5ec96c-5c8e-4e2c-a985-646f40337921'],
      [{ key: 'private-track' }],
    );
    queryClient.setQueryData(
      ['learner-content', '4d5ec96c-5c8e-4e2c-a985-646f40337921', 'algorithms', 'arrays-and-lists'],
      { article: { title: 'Private content' } },
    );
    queryClient.setQueryData(
      ['topic-progress', '4d5ec96c-5c8e-4e2c-a985-646f40337921', 'algorithms', 'arrays-and-lists'],
      { completedCheckpointKeys: ['private-checkpoint'], requiredCheckpointKeys: [] },
    );
    queryClient.setQueryData(['progress-summary', '4d5ec96c-5c8e-4e2c-a985-646f40337921'], {
      completedTopics: 1,
      totalTopics: 1,
      tracks: [],
    });
    queryClient.setQueryData(
      ['roadmap-graph', '4d5ec96c-5c8e-4e2c-a985-646f40337921'],
      [{ fromTrackKey: 'algorithms', toTrackKey: 'system-design' }],
    );
    renderControls(queryClient);

    await openAccountMenu();
    expect(screen.getByRole('link', { name: 'My account' })).toHaveAttribute('href', '/account');
    expect(screen.getByRole('button', { name: 'Sign out' })).toBeEnabled();
    expect(screen.queryByText('Account active')).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }));

    await waitFor(() => {
      expect(screen.getByRole('link', { name: 'Login' })).toBeInTheDocument();
    });
    expect(queryClient.getQueryData(['admin', 'users'])).toBeUndefined();
    expect(
      queryClient.getQueryData(['tracks', 'mine', '4d5ec96c-5c8e-4e2c-a985-646f40337921']),
    ).toBeUndefined();
    expect(
      queryClient.getQueryData([
        'learner-content',
        '4d5ec96c-5c8e-4e2c-a985-646f40337921',
        'algorithms',
        'arrays-and-lists',
      ]),
    ).toBeUndefined();
    expect(
      queryClient.getQueryData([
        'topic-progress',
        '4d5ec96c-5c8e-4e2c-a985-646f40337921',
        'algorithms',
        'arrays-and-lists',
      ]),
    ).toBeUndefined();
    expect(
      queryClient.getQueryData(['progress-summary', '4d5ec96c-5c8e-4e2c-a985-646f40337921']),
    ).toBeUndefined();
    expect(
      queryClient.getQueryData(['roadmap-graph', '4d5ec96c-5c8e-4e2c-a985-646f40337921']),
    ).toBeUndefined();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/session', {
      credentials: 'same-origin',
    });
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/csrf', {
      credentials: 'same-origin',
    });
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/logout', {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-CSRF-TOKEN': 'csrf-value' },
    });
  });

  it('keeps logout retriable when the request fails', async () => {
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(
          jsonResponse({
            authenticated: true,
            userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
            status: 'ACTIVE',
            administrator: true,
          }),
        )
        .mockResolvedValueOnce(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        )
        .mockResolvedValueOnce(new Response(null, { status: 503 })),
    );

    renderControls();

    expect(await screen.findByRole('link', { name: 'Admin' })).toHaveAttribute(
      'href',
      '/admin/users',
    );
    expect(screen.getByRole('link', { name: 'Preparation Track' })).toHaveAttribute(
      'href',
      '/roadmap',
    );
    await openAccountMenu();
    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Sign out failed. Try again.');
    expect(screen.getByRole('button', { name: 'Sign out' })).toBeEnabled();
  });

  it('does not expose admin navigation to an active learner', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({
          authenticated: true,
          userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
          status: 'ACTIVE',
          administrator: false,
        }),
      ),
    );

    renderControls();

    await openAccountMenu();
    expect(screen.getByRole('button', { name: 'Sign out' })).toBeEnabled();
    expect(screen.queryByText('Account active')).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Admin' })).not.toBeInTheDocument();
  });

  it('marks the current account navigation destination', async () => {
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    queryClient.setQueryData(['session'], {
      authenticated: true,
      userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
      status: 'ACTIVE',
      administrator: true,
    });
    const { router } = renderControls(queryClient, '/roadmap');

    expect(screen.getByRole('link', { name: 'Preparation Track' })).toHaveAttribute(
      'aria-current',
      'page',
    );
    expect(screen.getByRole('link', { name: 'Admin' })).not.toHaveAttribute('aria-current');

    await router.navigate('/admin/users');

    await waitFor(() => {
      expect(screen.getByRole('link', { name: 'Admin' })).toHaveAttribute('aria-current', 'page');
    });
    expect(screen.getByRole('link', { name: 'Preparation Track' })).not.toHaveAttribute(
      'aria-current',
    );
  });

  it('shows Preparation Track when an active learner has a track grant', async () => {
    const userId = '4d5ec96c-5c8e-4e2c-a985-646f40337921';
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) =>
        Promise.resolve(
          input === '/api/v1/learn/tracks'
            ? jsonResponse({ tracks: [{ key: 'algorithms', title: 'Algorithms', topics: [] }] })
            : jsonResponse({
                authenticated: true,
                userId,
                status: 'ACTIVE',
                administrator: false,
              }),
        ),
      ),
    );

    renderControls();

    expect(await screen.findByRole('link', { name: 'Preparation Track' })).toHaveAttribute(
      'href',
      '/roadmap',
    );
  });

  it('hides Preparation Track when an active learner has no track grants', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) =>
        Promise.resolve(
          input === '/api/v1/learn/tracks'
            ? jsonResponse({ tracks: [] })
            : jsonResponse({
                authenticated: true,
                userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
                status: 'ACTIVE',
                administrator: false,
              }),
        ),
      ),
    );

    renderControls();

    await openAccountMenu();
    expect(screen.getByRole('button', { name: 'Sign out' })).toBeEnabled();
    expect(screen.queryByText('Account active')).not.toBeInTheDocument();
    await waitFor(() => {
      expect(screen.queryByRole('link', { name: 'Preparation Track' })).not.toBeInTheDocument();
    });
  });

  it('lets an active learner retry a failed roadmap access check', async () => {
    const userId = '4d5ec96c-5c8e-4e2c-a985-646f40337921';
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/learn/tracks') {
        const learnerTrackRequestCount = fetchMock.mock.calls.filter(
          ([request]) => request === '/api/v1/learn/tracks',
        ).length;
        return Promise.resolve(
          learnerTrackRequestCount === 1
            ? jsonResponse({}, 503)
            : jsonResponse({
                tracks: [{ key: 'algorithms', title: 'Algorithms', topics: [] }],
              }),
        );
      }
      return Promise.resolve(
        jsonResponse({
          authenticated: true,
          userId,
          status: 'ACTIVE',
          administrator: false,
        }),
      );
    });
    vi.stubGlobal('fetch', fetchMock);

    renderControls();

    fireEvent.click(await screen.findByRole('button', { name: 'Retry roadmap' }));
    expect(await screen.findByRole('link', { name: 'Preparation Track' })).toHaveAttribute(
      'href',
      '/roadmap',
    );
  });

  it('refreshes a stale active session when the roadmap check is forbidden', async () => {
    let sessionRequestCount = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/learn/tracks') {
          return Promise.resolve(jsonResponse({}, 403));
        }
        sessionRequestCount += 1;
        return Promise.resolve(
          jsonResponse(
            sessionRequestCount === 1
              ? {
                  authenticated: true,
                  userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
                  status: 'ACTIVE',
                  administrator: false,
                }
              : {
                  authenticated: false,
                  userId: null,
                  status: null,
                  administrator: false,
                },
          ),
        );
      }),
    );

    renderControls();

    expect(await screen.findByRole('link', { name: 'Login' })).toHaveAttribute('href', '/login');
    expect(screen.queryByRole('button', { name: 'Retry roadmap' })).not.toBeInTheDocument();
    expect(sessionRequestCount).toBe(2);
  });
});
