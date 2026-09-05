import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { queryClient } from '../app/query-client';
import { appRoutes } from '../app/router';

const learner = {
  userId: '3cf25a9b-b3fd-4380-9a24-306ff9cead0e',
  email: 'learner@example.com',
  displayName: 'Learner Example',
  status: 'ACTIVE',
  createdAt: '2026-08-24T08:00:00Z',
};

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function renderPage() {
  queryClient.setQueryData(['session'], {
    authenticated: true,
    userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
    status: 'ACTIVE',
    administrator: true,
  });
  const router = createMemoryRouter(appRoutes, { initialEntries: ['/admin/users'] });
  return render(<RouterProvider router={router} />);
}

describe('admin users page', () => {
  beforeEach(() => {
    queryClient.clear();
  });

  afterEach(() => {
    cleanup();
    queryClient.clear();
    vi.restoreAllMocks();
  });

  it('lists registered users and grants a complete track', async () => {
    let granted = false;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        if (init?.method === 'POST') {
          granted = true;
          return Promise.resolve(new Response(null, { status: 204 }));
        }
        return Promise.resolve(
          jsonResponse({ tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted }] }),
        );
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    expect(await screen.findByRole('heading', { name: learner.displayName })).toBeInTheDocument();
    expect(screen.getByText(/Registered 24 Aug 2026/)).toBeInTheDocument();
    fireEvent.change(screen.getByRole('searchbox', { name: 'Search users' }), {
      target: { value: 'missing@example.com' },
    });
    expect(screen.getByRole('heading', { name: 'No users match your search' })).toBeInTheDocument();
    fireEvent.change(screen.getByRole('searchbox', { name: 'Search users' }), {
      target: { value: 'learner@' },
    });
    fireEvent.click(await screen.findByRole('button', { name: /Grant Algorithms to Learner/ }));

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Revoke Algorithms from Learner/ })).toBeEnabled();
    });
    const grantRequest = fetchMock.mock.calls.find(
      ([input, init]) =>
        input === `/api/v1/admin/users/${learner.userId}/track-grants` && init?.method === 'POST',
    );
    expect(grantRequest?.[1]?.headers).toEqual({
      'X-CSRF-TOKEN': 'csrf-value',
      'Content-Type': 'application/json',
    });
  });

  it('shows a clear empty state when nobody has registered', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() => Promise.resolve(jsonResponse({ users: [] }))),
    );

    renderPage();

    expect(await screen.findByRole('heading', { name: 'No registered users' })).toBeInTheDocument();
  });

  it('explains when the current user is not an administrator', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() => Promise.resolve(new Response(null, { status: 403 }))),
    );

    renderPage();

    expect(
      await screen.findByRole('heading', { name: 'Administrator access required' }),
    ).toBeInTheDocument();
    expect(screen.queryByText(learner.email)).not.toBeInTheDocument();
  });

  it('rejects a malformed users response', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() => Promise.resolve(jsonResponse({ users: [{}] }))),
    );

    renderPage();

    expect(
      await screen.findByRole('heading', { name: 'Registered users unavailable' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });
});
