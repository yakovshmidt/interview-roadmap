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

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  queryClient.setQueryData(['session'], {
    authenticated: true,
    userId: '8f08baaa-03ba-47f2-b958-32298ee61237',
    status: 'ACTIVE',
    administrator: true,
  });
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

    renderPage();

    expect(
      await screen.findByRole('heading', { name: 'Administrator access required' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Return to the roadmap' })).toHaveAttribute(
      'href',
      '/',
    );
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
});
