import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { AdminUsersPage } from './admin-users-page';

const learner = {
  userId: '5bd85100-f717-4e8a-9f15-d8d18b7a5668',
  email: 'learner@example.com',
  displayName: 'Ada Learner',
  status: 'PENDING',
  createdAt: '2026-09-03T12:00:00Z',
};

const approveLearner = `Approve ${learner.displayName}, ${learner.email}`;

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function renderPage({ loadActiveUsers = false } = {}) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false, staleTime: Number.POSITIVE_INFINITY } },
  });
  queryClient.setQueryData(['session'], {
    authenticated: true,
    userId: '8f08baaa-03ba-47f2-b958-32298ee61237',
    status: 'ACTIVE',
    administrator: true,
  });
  if (!loadActiveUsers) {
    queryClient.setQueryData(['admin', 'users', 'ACTIVE'], []);
  }
  const router = createMemoryRouter([{ path: '/admin/users', element: <AdminUsersPage /> }], {
    initialEntries: ['/admin/users'],
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

describe('admin users page', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('approves a pending user with the server CSRF token and refreshes the list', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    let listRequestCount = 0;
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;

      if (url === '/api/v1/admin/users?status=PENDING') {
        listRequestCount += 1;
        return Promise.resolve(jsonResponse({ users: listRequestCount === 1 ? [learner] : [] }));
      }
      if (url === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (url === `/api/v1/admin/users/${learner.userId}/approve` && init?.method === 'POST') {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      return Promise.reject(new Error(`Unexpected request: ${url}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    expect(await screen.findByRole('heading', { name: learner.displayName })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: approveLearner }));

    const emptyState = await screen.findByText('No pending users');
    await waitFor(() => {
      expect(emptyState).toHaveFocus();
    });
    expect(screen.getByText(`${learner.displayName} was approved.`)).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/csrf', {
      credentials: 'same-origin',
    });
    expect(fetchMock).toHaveBeenCalledWith(`/api/v1/admin/users/${learner.userId}/approve`, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-CSRF-TOKEN': 'csrf-value' },
    });
  });

  it('explains when the current user is not an administrator', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 403 })));

    renderPage({ loadActiveUsers: true });

    expect(await screen.findByRole('link', { name: 'Return to Blueprint home' })).toHaveAttribute(
      'href',
      '/',
    );
    expect(
      screen.getByRole('heading', { name: 'Administrator access required' }),
    ).toBeInTheDocument();
    expect(screen.queryByText('Active learners unavailable')).not.toBeInTheDocument();
    expect(screen.queryByText('No active learners')).not.toBeInTheDocument();
  });

  it('keeps a failed decision visible and retriable', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ users: [learner] }))
      .mockResolvedValueOnce(
        jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
      )
      .mockResolvedValueOnce(new Response(null, { status: 503 }));
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: approveLearner }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      `Could not approve ${learner.displayName} (${learner.email}).`,
    );
    expect(screen.getByRole('button', { name: 'Try again' })).toBeEnabled();
    await waitFor(() => {
      expect(screen.getByRole('button', { name: approveLearner })).toBeEnabled();
    });
  });

  it('refreshes a stale user after another administrator has decided it', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const staleAdjacentUser = {
      ...learner,
      userId: '87e9f835-cecf-411d-aea7-eb9d0eb39ab0',
      email: 'stale@example.com',
      displayName: 'Stale candidate',
    };
    const remainingUser = {
      ...learner,
      userId: '9d78b7e9-a721-4ab8-8b4c-e241ea96a41c',
      email: 'remaining@example.com',
      displayName: 'Remaining candidate',
    };
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ users: [learner, staleAdjacentUser] }))
      .mockResolvedValueOnce(
        jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
      )
      .mockResolvedValueOnce(new Response(null, { status: 409 }))
      .mockResolvedValueOnce(jsonResponse({ users: [remainingUser] }));
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: approveLearner }));

    const remainingAction = await screen.findByRole('button', {
      name: `Reject ${remainingUser.displayName}, ${remainingUser.email}`,
    });
    await waitFor(() => {
      expect(remainingAction).toHaveFocus();
    });
    expect(fetchMock).toHaveBeenCalledTimes(4);
  });

  it('does not approve when the administrator cancels confirmation', async () => {
    const confirmMock = vi.spyOn(window, 'confirm').mockReturnValue(false);
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ users: [learner] }));
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: approveLearner }));

    expect(confirmMock).toHaveBeenCalledWith(
      `Approve access for ${learner.displayName} (${learner.email})?`,
    );
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('distinguishes action controls when two users have the same display name', async () => {
    const otherLearner = {
      ...learner,
      userId: '87e9f835-cecf-411d-aea7-eb9d0eb39ab0',
      email: 'other@example.com',
    };
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(jsonResponse({ users: [learner, otherLearner] })),
    );

    renderPage();

    expect(await screen.findByRole('button', { name: approveLearner })).toBeInTheDocument();
    expect(
      screen.getByRole('button', {
        name: `Approve ${otherLearner.displayName}, ${otherLearner.email}`,
      }),
    ).toBeInTheDocument();
  });

  it('grants a track to an active learner and refreshes its authoritative state', async () => {
    const activeLearner = { ...learner, status: 'ACTIVE' };
    let trackRequestCount = 0;
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
      if (url === '/api/v1/admin/users?status=PENDING') {
        return Promise.resolve(jsonResponse({ users: [] }));
      }
      if (url === '/api/v1/admin/users?status=ACTIVE') {
        return Promise.resolve(jsonResponse({ users: [activeLearner] }));
      }
      if (url === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        if (init?.method === 'POST') {
          return Promise.resolve(new Response(null, { status: 204 }));
        }
        trackRequestCount += 1;
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: trackRequestCount > 1 },
            ],
          }),
        );
      }
      if (url === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${url}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage({ loadActiveUsers: true });

    fireEvent.click(
      await screen.findByRole('button', {
        name: `Grant Algorithms to ${learner.displayName}, ${learner.email}`,
      }),
    );

    expect(await screen.findByText('Granted')).toBeInTheDocument();
    expect(
      screen.getByText(`Algorithms was granted to ${learner.displayName} (${learner.email}).`),
    ).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(`/api/v1/admin/users/${learner.userId}/track-grants`, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-CSRF-TOKEN': 'csrf-value', 'Content-Type': 'application/json' },
      body: JSON.stringify({ trackKey: 'algorithms' }),
    });
  });

  it('confirms and revokes an active learner track', async () => {
    const confirmMock = vi.spyOn(window, 'confirm').mockReturnValue(true);
    const activeLearner = { ...learner, status: 'ACTIVE' };
    let trackRequestCount = 0;
    const revokeUrl = `/api/v1/admin/users/${learner.userId}/track-grants/algorithms`;
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
      if (url === '/api/v1/admin/users?status=PENDING') {
        return Promise.resolve(jsonResponse({ users: [] }));
      }
      if (url === '/api/v1/admin/users?status=ACTIVE') {
        return Promise.resolve(jsonResponse({ users: [activeLearner] }));
      }
      if (url === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        trackRequestCount += 1;
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: trackRequestCount === 1 },
            ],
          }),
        );
      }
      if (url === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (url === revokeUrl && init?.method === 'DELETE') {
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      return Promise.reject(new Error(`Unexpected request: ${url}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage({ loadActiveUsers: true });

    fireEvent.click(
      await screen.findByRole('button', {
        name: `Revoke Algorithms from ${learner.displayName}, ${learner.email}`,
      }),
    );

    expect(confirmMock).toHaveBeenCalledWith(
      `Revoke Algorithms from ${learner.displayName} (${learner.email})?`,
    );
    expect(await screen.findByText('Not granted')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(revokeUrl, {
      method: 'DELETE',
      credentials: 'same-origin',
      headers: { 'X-CSRF-TOKEN': 'csrf-value' },
    });
  });

  it('keeps a failed track grant visible and retriable', async () => {
    const activeLearner = { ...learner, status: 'ACTIVE' };
    let grantAttempts = 0;
    let trackGranted = false;
    const grantUrl = `/api/v1/admin/users/${learner.userId}/track-grants`;
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
      if (url === '/api/v1/admin/users?status=PENDING') {
        return Promise.resolve(jsonResponse({ users: [] }));
      }
      if (url === '/api/v1/admin/users?status=ACTIVE') {
        return Promise.resolve(jsonResponse({ users: [activeLearner] }));
      }
      if (url === grantUrl && init?.method !== 'POST') {
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: trackGranted }],
          }),
        );
      }
      if (url === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (url === grantUrl && init?.method === 'POST') {
        grantAttempts += 1;
        if (grantAttempts === 1) {
          return Promise.resolve(new Response(null, { status: 503 }));
        }
        trackGranted = true;
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      return Promise.reject(new Error(`Unexpected request: ${url}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage({ loadActiveUsers: true });

    fireEvent.click(
      await screen.findByRole('button', {
        name: `Grant Algorithms to ${learner.displayName}, ${learner.email}`,
      }),
    );
    expect(await screen.findByRole('alert')).toHaveTextContent(
      `Could not update Algorithms for ${learner.displayName} (${learner.email}).`,
    );

    fireEvent.click(
      screen.getByRole('button', {
        name: `Try updating Algorithms for ${learner.displayName}, ${learner.email} again`,
      }),
    );

    expect(await screen.findByText('Granted')).toBeInTheDocument();
    expect(grantAttempts).toBe(2);
  });

  it('refreshes track options and focuses a remaining track after a 404', async () => {
    const activeLearner = { ...learner, status: 'ACTIVE' };
    let trackRequests = 0;
    const grantUrl = `/api/v1/admin/users/${learner.userId}/track-grants`;
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
      if (url === '/api/v1/admin/users?status=PENDING') {
        return Promise.resolve(new Response(null, { status: 503 }));
      }
      if (url === '/api/v1/admin/users?status=ACTIVE') {
        return Promise.resolve(jsonResponse({ users: [activeLearner] }));
      }
      if (url === grantUrl && init?.method !== 'POST') {
        trackRequests += 1;
        return Promise.resolve(
          jsonResponse({
            tracks: [
              ...(trackRequests === 1
                ? [{ trackKey: 'algorithms', title: 'Algorithms', granted: false }]
                : []),
              { trackKey: 'java', title: 'Java Backend', granted: false },
            ],
          }),
        );
      }
      if (url === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (url === grantUrl && init?.method === 'POST') {
        return Promise.resolve(new Response(null, { status: 404 }));
      }
      return Promise.reject(new Error(`Unexpected request: ${url}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage({ loadActiveUsers: true });

    fireEvent.click(
      await screen.findByRole('button', {
        name: `Grant Algorithms to ${learner.displayName}, ${learner.email}`,
      }),
    );

    const remainingAction = await screen.findByRole('button', {
      name: `Grant Java Backend to ${learner.displayName}, ${learner.email}`,
    });
    await waitFor(() => {
      expect(remainingAction).toHaveFocus();
    });
    expect(trackRequests).toBe(2);
  });

  it('refreshes active learners and restores section focus after a status conflict', async () => {
    const activeLearner = { ...learner, status: 'ACTIVE' };
    let activeUserRequests = 0;
    const grantUrl = `/api/v1/admin/users/${learner.userId}/track-grants`;
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
      if (url === '/api/v1/admin/users?status=PENDING') {
        return Promise.resolve(jsonResponse({ users: [] }));
      }
      if (url === '/api/v1/admin/users?status=ACTIVE') {
        activeUserRequests += 1;
        return Promise.resolve(
          jsonResponse({ users: activeUserRequests === 1 ? [activeLearner] : [] }),
        );
      }
      if (url === grantUrl && init?.method !== 'POST') {
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: false }],
          }),
        );
      }
      if (url === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (url === grantUrl && init?.method === 'POST') {
        return Promise.resolve(new Response(null, { status: 409 }));
      }
      return Promise.reject(new Error(`Unexpected request: ${url}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage({ loadActiveUsers: true });

    fireEvent.click(
      await screen.findByRole('button', {
        name: `Grant Algorithms to ${learner.displayName}, ${learner.email}`,
      }),
    );

    expect(await screen.findByText('No active learners')).toBeInTheDocument();
    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Active learners' })).toHaveFocus();
    });
    expect(activeUserRequests).toBe(2);
  });
});
