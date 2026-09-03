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
    fireEvent.click(screen.getByRole('button', { name: `Approve ${learner.displayName}` }));

    expect(await screen.findByText('No pending users')).toBeInTheDocument();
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
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ users: [learner] }))
      .mockResolvedValueOnce(
        jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
      )
      .mockResolvedValueOnce(new Response(null, { status: 409 }));
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: `Approve ${learner.displayName}` }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'The user could not be updated. Refresh the list and try again.',
    );
    await waitFor(() => {
      expect(screen.getByRole('button', { name: `Approve ${learner.displayName}` })).toBeEnabled();
    });
  });
});
