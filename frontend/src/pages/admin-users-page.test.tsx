import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { queryClient } from '../app/query-client';
import { appRoutes } from '../app/router';

const learner = {
  userId: '3cf25a9b-b3fd-4380-9a24-306ff9cead0e',
  email: 'learner@example.com',
  emailVerified: true,
  displayName: 'Learner Example',
  status: 'ACTIVE',
  createdAt: '2026-08-24T08:00:00Z',
  administrator: false,
};

const administrator = {
  ...learner,
  userId: '71823235-1ba4-46ae-960c-1cf891e58cb9',
  email: 'admin@example.com',
  emailVerified: true,
  displayName: 'Administrator Example',
  administrator: true,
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
    expect(screen.getByRole('status')).toHaveTextContent('1 of 1 user shown');
    fireEvent.change(screen.getByRole('searchbox', { name: 'Search users' }), {
      target: { value: 'missing@example.com' },
    });
    expect(screen.getByRole('heading', { name: 'No users match your search' })).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('0 of 1 user shown');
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

  it('labels an unverified local email', async () => {
    const unverifiedLearner = { ...learner, emailVerified: false };
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/admin/users') {
          return Promise.resolve(jsonResponse({ users: [unverifiedLearner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(jsonResponse({ tracks: [] }));
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();

    expect(await screen.findByText('Unverified email')).toBeInTheDocument();
  });

  it('shows administrators with implicit access instead of grant controls', async () => {
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [administrator] }));
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    expect(await screen.findByText('Administrator · All active tracks')).toBeVisible();
    expect(screen.queryByRole('button', { name: /Algorithms/ })).not.toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('shows suspended accounts without loading grant controls', async () => {
    const suspendedLearner = { ...administrator, status: 'SUSPENDED' };
    const fetchMock = vi.fn((input: string) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [suspendedLearner] }));
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();

    expect(await screen.findByText('Account suspended')).toBeVisible();
    expect(screen.queryByText('Administrator · All active tracks')).not.toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('keeps a grant when revoke confirmation is cancelled', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false);
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        if (init?.method === 'DELETE') {
          return Promise.reject(new Error('Revoke must not be sent'));
        }
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: true }],
          }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Revoke Algorithms from Learner/ }));

    expect(confirm).toHaveBeenCalledOnce();
    expect(fetchMock.mock.calls.some(([, init]) => init?.method === 'DELETE')).toBe(false);
  });

  it('revokes a granted track after confirmation', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    let granted = true;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants/algorithms`) {
        expect(init?.method).toBe('DELETE');
        granted = false;
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({ tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted }] }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Revoke Algorithms from Learner/ }));

    expect(
      await screen.findByRole('button', { name: /Grant Algorithms to Learner/ }),
    ).toBeEnabled();
  });

  it('retries a failed grant mutation', async () => {
    let granted = false;
    let grantAttempts = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        if (init?.method === 'POST') {
          grantAttempts += 1;
          if (grantAttempts === 1) {
            return Promise.resolve(new Response(null, { status: 503 }));
          }
          granted = true;
          return Promise.resolve(new Response(null, { status: 204 }));
        }
        return Promise.resolve(
          jsonResponse({ tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted }] }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Grant Algorithms to Learner/ }));
    fireEvent.click(
      await screen.findByRole('button', { name: /Try updating Algorithms .* again/ }),
    );

    expect(
      await screen.findByRole('button', { name: /Revoke Algorithms from Learner/ }),
    ).toBeEnabled();
    expect(grantAttempts).toBe(2);
  });

  it('refreshes stale track options after a not-found mutation', async () => {
    let optionsReads = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/admin/users') {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        if (init?.method === 'POST') {
          return Promise.resolve(new Response(null, { status: 404 }));
        }
        optionsReads += 1;
        return Promise.resolve(
          jsonResponse({
            tracks:
              optionsReads === 1
                ? [{ trackKey: 'algorithms', title: 'Algorithms', granted: false }]
                : [{ trackKey: 'system-design', title: 'System Design', granted: false }],
          }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Grant Algorithms to Learner/ }));

    const refreshedAction = await screen.findByRole('button', {
      name: /Grant System Design to Learner/,
    });
    await waitFor(() => {
      expect(refreshedAction).toHaveFocus();
    });
    expect(optionsReads).toBe(2);
  });

  it('refreshes stale users after a conflict mutation', async () => {
    let usersReads = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/admin/users') {
        usersReads += 1;
        return Promise.resolve(
          jsonResponse({
            users: [usersReads === 1 ? learner : { ...learner, status: 'SUSPENDED' }],
          }),
        );
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        if (init?.method === 'POST') {
          return Promise.resolve(new Response(null, { status: 409 }));
        }
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: false }],
          }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Grant Algorithms to Learner/ }));

    expect(await screen.findByText('Account suspended')).toBeVisible();
    const usersHeading = screen.getByRole('heading', { name: 'Registered users' });
    await waitFor(() => {
      expect(usersHeading).toHaveFocus();
    });
    expect(usersReads).toBe(2);
  });

  it('restores focus after registered users are retried', async () => {
    let attempts = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/admin/users') {
          attempts += 1;
          return Promise.resolve(
            attempts === 1
              ? new Response(null, { status: 503 })
              : jsonResponse({ users: [learner] }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(jsonResponse({ tracks: [] }));
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: 'Try again' }));

    const heading = await screen.findByRole('heading', { name: learner.displayName });
    await waitFor(() => {
      expect(heading).toHaveFocus();
    });
  });

  it('restores focus after track options are retried', async () => {
    let attempts = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/admin/users') {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          attempts += 1;
          return Promise.resolve(
            attempts === 1
              ? new Response(null, { status: 503 })
              : jsonResponse({
                  tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: false }],
                }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    const alert = await screen.findByRole('alert');
    fireEvent.click(within(alert).getByRole('button', { name: 'Try again' }));

    const grant = await screen.findByRole('button', { name: /Grant Algorithms to Learner/ });
    await waitFor(() => {
      expect(grant).toHaveFocus();
    });
  });

  it('shows a clear empty state when nobody has registered', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() => Promise.resolve(jsonResponse({ users: [] }))),
    );

    renderPage();

    expect(await screen.findByRole('heading', { name: 'No users yet' })).toBeInTheDocument();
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
      await screen.findByRole('heading', { name: 'Could not load users' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });
});
