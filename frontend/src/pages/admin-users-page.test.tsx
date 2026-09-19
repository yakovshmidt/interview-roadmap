import axe from 'axe-core';
import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { queryClient } from '../app/query-client';
import { appRoutes } from '../app/router';

function firePointerEvent(target: Element, type: string, clientX: number, clientY: number) {
  const event = new MouseEvent(type, { bubbles: true, clientX, clientY });
  Object.defineProperty(event, 'pointerId', { value: 7 });
  fireEvent(target, event);
}

function connectionArrowName(from: string, to: string) {
  return `Select arrow: Remove connection from ${from} to ${to}`;
}

function connectionArrow(graph: HTMLElement, from: string, to: string) {
  return within(graph).getByRole('button', { name: connectionArrowName(from, to) });
}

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

const secondLearner = {
  ...learner,
  userId: '7e9d43a8-e49c-4e23-9bb5-a6a5fd77c2f1',
  email: 'second.learner@example.com',
  displayName: 'Second Learner',
};

const faangTemplate = {
  id: '77f328cc-6f95-4e35-8827-96a156c50867',
  name: 'FAANG preparation',
  description: 'Standard preparation path.',
  version: 0,
  trackCount: 5,
};

function jsonResponse(body: unknown, status = 200) {
  let responseBody =
    typeof body === 'object' && body !== null && 'edges' in body && !('version' in body)
      ? { version: 0, ...body }
      : body;
  if (
    typeof responseBody === 'object' &&
    responseBody !== null &&
    'users' in responseBody &&
    !('page' in responseBody)
  ) {
    const users = (responseBody as { users: readonly unknown[] }).users;
    responseBody = {
      ...responseBody,
      page: 0,
      size: 20,
      totalElements: users.length,
      totalPages: users.length === 0 ? 0 : 1,
    };
  }
  return new Response(JSON.stringify(responseBody), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function renderPage(administratorId = '4d5ec96c-5c8e-4e2c-a985-646f40337921') {
  queryClient.setQueryData(['session'], {
    authenticated: true,
    userId: administratorId,
    status: 'ACTIVE',
    administrator: true,
  });
  const router = createMemoryRouter(appRoutes, { initialEntries: ['/admin/users'] });
  return render(<RouterProvider router={router} />);
}

function renderUncachedPage() {
  const router = createMemoryRouter(appRoutes, { initialEntries: ['/admin/users'] });
  return render(<RouterProvider router={router} />);
}

describe('admin users page', () => {
  beforeEach(() => {
    queryClient.clear();
    queryClient.setQueryData(['admin', 'roadmap-templates'], [faangTemplate]);
  });

  afterEach(() => {
    cleanup();
    queryClient.clear();
    vi.restoreAllMocks();
  });

  it('lists registered users and grants a complete track', async () => {
    let granted = false;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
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
        if (input.startsWith('/api/v1/admin/users?')) {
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

  it('sends search, filter, sort, and pagination to the server', async () => {
    const requests: string[] = [];
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          requests.push(input);
          const parameters = new URL(input, 'http://localhost').searchParams;
          const currentPage = Number(parameters.get('page'));
          return Promise.resolve(
            jsonResponse({
              users: [currentPage === 0 ? learner : secondLearner],
              page: currentPage,
              size: 20,
              totalElements: 21,
              totalPages: 2,
            }),
          );
        }
        if (input.endsWith('/track-grants')) {
          return Promise.resolve(jsonResponse({ tracks: [] }));
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    expect(await screen.findByRole('heading', { name: learner.displayName })).toBeVisible();
    expect(screen.getByRole('searchbox', { name: 'Search users' })).toHaveAttribute(
      'maxlength',
      '200',
    );
    fireEvent.change(screen.getByRole('searchbox', { name: 'Search users' }), {
      target: { value: 'second' },
    });
    fireEvent.change(screen.getByLabelText('Filter by account status'), {
      target: { value: 'ACTIVE' },
    });
    fireEvent.change(screen.getByLabelText('Sort accounts'), {
      target: { value: 'name:ASC' },
    });
    await waitFor(() => {
      expect(requests.some((request) => request.includes('search=second'))).toBe(true);
    });
    const filteredRequest = requests.at(-1);
    expect(filteredRequest).toContain('status=ACTIVE');
    expect(filteredRequest).toContain('sort=name');
    expect(filteredRequest).toContain('direction=ASC');

    fireEvent.change(screen.getByRole('searchbox', { name: 'Search users' }), {
      target: { value: '' },
    });
    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Next' })).toBeEnabled();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Next' }));
    await waitFor(() => {
      expect(requests.at(-1)).toContain('page=1');
    });
  });

  it('lets an administrator configure their personal roadmap tracks', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    let granted = true;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [administrator] }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === `/api/v1/admin/users/${administrator.userId}/track-grants/algorithms`) {
        expect(init?.method).toBe('DELETE');
        granted = false;
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input === `/api/v1/admin/users/${administrator.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted }],
          }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);
    const learnerKeys = [
      ['tracks', 'mine', administrator.userId],
      ['roadmap-graph', administrator.userId],
      ['progress-summary', administrator.userId],
    ] as const;
    learnerKeys.forEach((key) => queryClient.setQueryData(key, { stale: true }));

    renderPage(administrator.userId);
    fireEvent.click(await screen.findByRole('button', { name: 'Administrators' }));

    expect(await screen.findByRole('heading', { name: administrator.displayName })).toBeVisible();
    expect(await screen.findByText('Personal roadmap tracks')).toBeVisible();
    const trackTable = screen.getByRole('table', {
      name: `Personal roadmap tracks for ${administrator.displayName}`,
    });
    expect(
      within(trackTable)
        .getAllByRole('columnheader')
        .map((header) => header.textContent),
    ).toEqual(['Track', 'Status', 'Action']);
    expect(within(trackTable).getByRole('rowheader', { name: 'Algorithms' })).toBeVisible();
    expect(
      screen.getByRole('button', {
        name: `Remove Algorithms from ${administrator.displayName}'s personal roadmap`,
      }),
    ).toBeVisible();
    expect(
      screen.getByRole('button', { name: /Configure roadmap for Administrator Example/ }),
    ).toBeVisible();
    fireEvent.click(
      screen.getByRole('button', {
        name: `Remove Algorithms from ${administrator.displayName}'s personal roadmap`,
      }),
    );
    expect(
      await screen.findByRole('button', {
        name: `Add Algorithms to ${administrator.displayName}'s personal roadmap`,
      }),
    ).toBeEnabled();
    learnerKeys.forEach((key) => {
      expect(queryClient.getQueryState(key)?.isInvalidated).toBe(true);
    });
  });

  it('only lets an administrator edit their own roadmap', async () => {
    const otherAdministrator = {
      ...administrator,
      userId: 'd288333d-92e8-4879-9a84-9777cbe6a4fa',
      email: 'other-admin@example.com',
      displayName: 'Other Administrator',
    };
    const fetchMock = vi.fn((input: string) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [administrator, otherAdministrator] }));
      }
      if (input === `/api/v1/admin/users/${administrator.userId}/track-grants`) {
        return Promise.resolve(jsonResponse({ tracks: [] }));
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage(administrator.userId);
    fireEvent.click(await screen.findByRole('button', { name: 'Administrators' }));

    expect(await screen.findByText('Managed by this administrator')).toBeVisible();
    expect(
      screen.queryByRole('button', { name: /Configure roadmap for Other Administrator/ }),
    ).not.toBeInTheDocument();
    expect(
      fetchMock.mock.calls.some(
        ([input]) => input === `/api/v1/admin/users/${otherAdministrator.userId}/track-grants`,
      ),
    ).toBe(false);
    expect(queryClient.getQueryData(['session'])).toMatchObject({
      authenticated: true,
      userId: administrator.userId,
      administrator: true,
    });

    fireEvent.change(screen.getByRole('searchbox', { name: 'Search administrators' }), {
      target: { value: 'missing@example.com' },
    });
    expect(
      screen.getByRole('heading', { name: 'No administrators match your search' }),
    ).toBeVisible();
  });

  it('shows suspended accounts without loading grant controls', async () => {
    const suspendedLearner = { ...administrator, status: 'SUSPENDED' };
    const fetchMock = vi.fn((input: string) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [suspendedLearner] }));
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: 'Administrators' }));

    expect(await screen.findByText('Account suspended')).toBeVisible();
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it('keeps a grant when revoke confirmation is cancelled', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false);
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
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
      if (input.startsWith('/api/v1/admin/users?')) {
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
      if (input.startsWith('/api/v1/admin/users?')) {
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
      if (input.startsWith('/api/v1/admin/users?')) {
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
      if (input.startsWith('/api/v1/admin/users?')) {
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
    const usersHeading = screen.getByRole('heading', { name: 'Accounts' });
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
        if (input.startsWith('/api/v1/admin/users?')) {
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

  it('restores focus after retrying into an empty account tab', async () => {
    let attempts = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          attempts += 1;
          return Promise.resolve(
            attempts === 1
              ? new Response(null, { status: 503 })
              : jsonResponse({ users: [administrator] }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage(administrator.userId);
    fireEvent.click(await screen.findByRole('button', { name: 'Try again' }));

    const heading = await screen.findByRole('heading', { name: 'No users yet' });
    await waitFor(() => {
      expect(heading).toHaveFocus();
    });
  });

  it('restores focus after track options are retried', async () => {
    let attempts = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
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

  it('builds and saves an ordered roadmap from granted tracks', async () => {
    let savedEdges: unknown;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
              { trackKey: 'job-search', title: 'Job Search', granted: false },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (init?.method === 'PUT') {
          if (typeof init.body !== 'string') throw new Error('Expected a JSON request body');
          savedEdges = JSON.parse(init.body);
          return Promise.resolve(jsonResponse(savedEdges));
        }
        return Promise.resolve(
          jsonResponse({
            edges: [],
            startTrackKeys: ['algorithms'],
            endTrackKeys: ['cv'],
            nodes: [
              { trackKey: 'algorithms', x: 700, y: 500 },
              { trackKey: 'cv', x: 700, y: 200 },
            ],
          }),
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));

    expect(
      await screen.findByRole('heading', { name: `Roadmap for ${learner.displayName}` }),
    ).toBeVisible();
    const trackGraph = await screen.findByRole('region', { name: 'Roadmap graph' });
    const historyControls = screen.getByRole('group', { name: 'Roadmap edit history' });
    const undo = within(historyControls).getByRole('button', { name: 'Undo' });
    const redo = within(historyControls).getByRole('button', { name: 'Redo' });
    const algorithmsNode = within(trackGraph).getByLabelText('Algorithms roadmap node');
    expect(algorithmsNode).toHaveStyle({ left: '700px', top: '500px' });
    fireEvent.click(within(historyControls).getByRole('button', { name: 'Auto layout' }));
    expect(algorithmsNode).not.toHaveStyle({ left: '700px', top: '500px' });
    fireEvent.click(undo);
    expect(algorithmsNode).toHaveStyle({ left: '700px', top: '500px' });
    expect(redo).toBeEnabled();
    const zoomControls = screen.getByRole('group', { name: 'Roadmap zoom controls' });
    const zoomOut = within(zoomControls).getByRole('button', { name: 'Zoom out' });
    const zoomIn = within(zoomControls).getByRole('button', { name: 'Zoom in' });
    const resetZoom = within(zoomControls).getByRole('button', { name: 'Reset zoom' });
    const fitScreen = within(zoomControls).getByRole('button', { name: 'Fit screen' });
    Object.defineProperties(trackGraph, {
      clientWidth: { configurable: true, value: 700 },
      clientHeight: { configurable: true, value: 500 },
    });
    expect(within(zoomControls).getByText('100%')).toBeVisible();
    expect(connectionArrow(trackGraph, 'Start', 'Algorithms')).toHaveStyle({ strokeWidth: '44' });
    fireEvent.click(zoomOut);
    fireEvent.click(zoomOut);
    expect(within(zoomControls).getByText('50%')).toBeVisible();
    expect(connectionArrow(trackGraph, 'Start', 'Algorithms')).toHaveStyle({ strokeWidth: '88' });
    fireEvent.click(zoomOut);
    expect(within(zoomControls).getByText('25%')).toBeVisible();
    expect(zoomOut).toBeDisabled();
    expect(connectionArrow(trackGraph, 'Start', 'Algorithms')).toHaveStyle({ strokeWidth: '176' });
    fireEvent.click(resetZoom);
    fireEvent.click(zoomIn);
    expect(within(zoomControls).getByText('125%')).toBeVisible();
    fireEvent.click(zoomIn);
    expect(within(zoomControls).getByText('150%')).toBeVisible();
    expect(zoomIn).toBeDisabled();
    expect(connectionArrow(trackGraph, 'Start', 'Algorithms')).toHaveStyle({
      strokeWidth: String(44 / 1.5),
    });
    expect(
      screen.getByRole('button', { name: `Save roadmap for ${learner.displayName}` }),
    ).toBeDisabled();
    fireEvent.click(resetZoom);
    expect(within(zoomControls).getByText('100%')).toBeVisible();
    fireEvent.click(fitScreen);
    expect(within(zoomControls).getByText('60%')).toBeVisible();
    fireEvent.click(resetZoom);
    expect(within(trackGraph).getByLabelText('Start roadmap terminal')).toBeVisible();
    expect(within(trackGraph).getByLabelText('End roadmap terminal')).toBeVisible();
    fireEvent.keyDown(
      within(trackGraph).getByRole('button', {
        name: 'Select arrow: Remove connection from Start to Algorithms',
      }),
      { key: 'Enter' },
    );
    expect(
      screen.getByText('Connect Start and End so every granted track belongs to the roadmap.'),
    ).toBeVisible();
    expect(
      screen.getByRole('button', { name: `Save roadmap for ${learner.displayName}` }),
    ).toBeDisabled();
    expect(undo).toBeEnabled();
    expect(redo).toBeDisabled();
    fireEvent.click(undo);
    expect(connectionArrow(trackGraph, 'Start', 'Algorithms')).toBeVisible();
    expect(redo).toBeEnabled();
    Object.defineProperty(algorithmsNode, 'setPointerCapture', {
      configurable: true,
      value: vi.fn(),
    });
    Object.defineProperty(algorithmsNode, 'releasePointerCapture', {
      configurable: true,
      value: vi.fn(),
    });
    firePointerEvent(algorithmsNode, 'pointerdown', 700, 500);
    firePointerEvent(algorithmsNode, 'pointerup', 700, 500);
    expect(redo).toBeEnabled();
    fireEvent.click(redo);
    expect(
      within(trackGraph).queryByRole('button', {
        name: connectionArrowName('Start', 'Algorithms'),
      }),
    ).not.toBeInTheDocument();
    fireEvent.click(
      within(trackGraph).getByRole('button', { name: 'Start connection from Start' }),
    );
    fireEvent.click(
      within(trackGraph).getByRole('button', { name: 'Place Algorithms after Start' }),
    );
    expect(connectionArrow(trackGraph, 'Start', 'Algorithms')).toBeVisible();
    fireEvent.click(
      within(trackGraph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(within(trackGraph).getByRole('button', { name: 'Place CV after Algorithms' }));
    expect(connectionArrow(trackGraph, 'Algorithms', 'CV')).toBeVisible();
    fireEvent.click(
      screen.getByRole('button', { name: `Save roadmap for ${learner.displayName}` }),
    );

    await waitFor(() => {
      expect(savedEdges).toMatchObject({
        expectedVersion: 0,
        edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }],
        startTrackKeys: ['algorithms'],
        endTrackKeys: ['cv'],
      });
      expect((savedEdges as { nodes: unknown[] }).nodes).toHaveLength(2);
    });
    const saveRequest = fetchMock.mock.calls.find(
      ([input, init]) =>
        input === `/api/v1/admin/users/${learner.userId}/roadmap` && init?.method === 'PUT',
    );
    expect(saveRequest?.[1]?.headers).toEqual({
      'X-CSRF-TOKEN': 'csrf-value',
      'Content-Type': 'application/json',
    });
  });

  it('applies a saved roadmap template after explicit confirmation', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);
    let appliedRequest: unknown;
    const tracks = [
      { trackKey: 'algorithms', title: 'Algorithms', granted: true },
      { trackKey: 'system-design', title: 'System Design', granted: true },
      { trackKey: 'behavioral', title: 'Behavioral', granted: true },
      { trackKey: 'cv', title: 'CV', granted: true },
      { trackKey: 'job-search', title: 'Job Search', granted: true },
    ];
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string, init?: RequestInit) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(jsonResponse({ tracks }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          return Promise.resolve(
            jsonResponse({
              version: 4,
              edges: [],
              nodes: tracks.map(({ trackKey }, index) => ({ trackKey, x: 100, y: index * 200 })),
              startTrackKeys: tracks.map(({ trackKey }) => trackKey),
              endTrackKeys: tracks.map(({ trackKey }) => trackKey),
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap-template`) {
          if (typeof init?.body !== 'string') throw new Error('Expected template request body');
          appliedRequest = JSON.parse(init.body);
          return Promise.resolve(
            jsonResponse({
              version: 5,
              edges: [],
              nodes: tracks.map(({ trackKey }, index) => ({ trackKey, x: 100, y: index * 200 })),
              startTrackKeys: tracks.map(({ trackKey }) => trackKey),
              endTrackKeys: tracks.map(({ trackKey }) => trackKey),
            }),
          );
        }
        if (input === '/api/v1/auth/csrf') {
          return Promise.resolve(
            jsonResponse({
              token: 'csrf-value',
              headerName: 'X-CSRF-TOKEN',
              parameterName: '_csrf',
            }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    fireEvent.change(await screen.findByLabelText('Roadmap template'), {
      target: { value: faangTemplate.id },
    });
    fireEvent.click(
      screen.getByRole('button', {
        name: `Apply selected roadmap template to ${learner.displayName}`,
      }),
    );

    await waitFor(() => {
      expect(appliedRequest).toEqual({
        templateId: faangTemplate.id,
        expectedTemplateVersion: faangTemplate.version,
        expectedRoadmapVersion: 4,
      });
    });
    expect(confirm).toHaveBeenCalledWith(
      `Apply this template to ${learner.displayName}? It will replace track access and the current roadmap.`,
    );
  });

  it('creates a roadmap template from the current visual path', async () => {
    let createdTemplate: unknown;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string, init?: RequestInit) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: true }],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          return Promise.resolve(
            jsonResponse({
              version: 0,
              edges: [],
              nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
              startTrackKeys: ['algorithms'],
              endTrackKeys: ['algorithms'],
            }),
          );
        }
        if (input === '/api/v1/admin/roadmap-templates' && init?.method === 'POST') {
          if (typeof init.body !== 'string') throw new Error('Expected template request body');
          createdTemplate = JSON.parse(init.body);
          return Promise.resolve(
            jsonResponse({
              id: '91cd706f-c0d7-4d79-bda1-600f443f7665',
              name: 'Backend preparation',
              description: 'A focused path.',
              version: 0,
              trackKeys: ['algorithms'],
              edges: [],
              nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
              startTrackKeys: ['algorithms'],
              endTrackKeys: ['algorithms'],
            }),
          );
        }
        if (input === '/api/v1/auth/csrf') {
          return Promise.resolve(
            jsonResponse({
              token: 'csrf-value',
              headerName: 'X-CSRF-TOKEN',
              parameterName: '_csrf',
            }),
          );
        }
        if (input === '/api/v1/admin/roadmap-templates') {
          return Promise.resolve(jsonResponse({ templates: [faangTemplate] }));
        }
        return Promise.reject(new Error(`Unexpected request: ${input} ${init?.method ?? 'GET'}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    fireEvent.click(
      await screen.findByRole('button', { name: 'Save current roadmap path as a new template' }),
    );
    fireEvent.change(screen.getByLabelText('Template name'), {
      target: { value: 'Backend preparation' },
    });
    fireEvent.change(screen.getByLabelText('Template description'), {
      target: { value: 'A focused path.' },
    });
    fireEvent.click(
      screen.getByRole('button', { name: 'Create roadmap template from current path' }),
    );

    await waitFor(() => {
      expect(createdTemplate).toEqual({
        name: 'Backend preparation',
        description: 'A focused path.',
        trackKeys: ['algorithms'],
        edges: [],
        nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
        startTrackKeys: ['algorithms'],
        endTrackKeys: ['algorithms'],
      });
    });
    expect(await screen.findByText(/Backend preparation was added/)).toBeInTheDocument();
    await waitFor(() => {
      expect(
        screen.getByRole('button', { name: 'Save current roadmap path as a new template' }),
      ).toHaveFocus();
    });
  });

  it('edits template metadata and graph with optimistic concurrency', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);
    let updatedTemplate: unknown;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: true }],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        return Promise.resolve(
          jsonResponse({
            version: 0,
            edges: [],
            nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
            startTrackKeys: ['algorithms'],
            endTrackKeys: ['algorithms'],
          }),
        );
      }
      if (
        input === `/api/v1/admin/roadmap-templates/${faangTemplate.id}` &&
        init?.method === 'PUT'
      ) {
        if (typeof init.body !== 'string') throw new Error('Expected template request body');
        updatedTemplate = JSON.parse(init.body);
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === '/api/v1/admin/roadmap-templates') {
        return Promise.resolve(jsonResponse({ templates: [faangTemplate] }));
      }
      return Promise.reject(new Error(`Unexpected request: ${input} ${init?.method ?? 'GET'}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const selector = await screen.findByLabelText('Roadmap template');
    fireEvent.change(selector, { target: { value: faangTemplate.id } });
    fireEvent.click(
      screen.getByRole('button', { name: 'Replace selected template with current roadmap path' }),
    );
    expect(screen.getByLabelText('Template name')).toHaveValue(faangTemplate.name);
    fireEvent.change(screen.getByLabelText('Template name'), {
      target: { value: 'Senior interview preparation' },
    });
    fireEvent.change(screen.getByLabelText('Template description'), {
      target: { value: 'Updated description.' },
    });
    fireEvent.click(
      screen.getByRole('button', { name: 'Save changes to selected roadmap template' }),
    );

    await waitFor(() => {
      expect(updatedTemplate).toEqual({
        expectedVersion: faangTemplate.version,
        name: 'Senior interview preparation',
        description: 'Updated description.',
        trackKeys: ['algorithms'],
        edges: [],
        nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
        startTrackKeys: ['algorithms'],
        endTrackKeys: ['algorithms'],
      });
    });
    expect(confirm).toHaveBeenCalledWith(`Replace ${faangTemplate.name} with the current path?`);
    expect(await screen.findByText(/Senior interview preparation was updated/)).toBeVisible();
    await waitFor(() => {
      expect(selector).toHaveFocus();
    });
  });

  it('deletes a selected template only after confirmation', async () => {
    const confirm = vi
      .spyOn(window, 'confirm')
      .mockReturnValueOnce(false)
      .mockReturnValueOnce(true);
    let deleteCount = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: true }],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        return Promise.resolve(
          jsonResponse({
            version: 0,
            edges: [],
            nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
            startTrackKeys: ['algorithms'],
            endTrackKeys: ['algorithms'],
          }),
        );
      }
      if (
        input ===
          `/api/v1/admin/roadmap-templates/${faangTemplate.id}?expectedVersion=${String(faangTemplate.version)}` &&
        init?.method === 'DELETE'
      ) {
        deleteCount += 1;
        return Promise.resolve(new Response(null, { status: 204 }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          jsonResponse({ token: 'csrf-value', headerName: 'X-CSRF-TOKEN', parameterName: '_csrf' }),
        );
      }
      if (input === '/api/v1/admin/roadmap-templates') {
        return Promise.resolve(jsonResponse({ templates: [] }));
      }
      return Promise.reject(new Error(`Unexpected request: ${input} ${init?.method ?? 'GET'}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const selector = await screen.findByLabelText('Roadmap template');
    fireEvent.change(selector, { target: { value: faangTemplate.id } });
    const remove = screen.getByRole('button', { name: 'Delete selected roadmap template' });
    fireEvent.click(remove);
    expect(deleteCount).toBe(0);
    fireEvent.click(remove);

    await waitFor(() => {
      expect(deleteCount).toBe(1);
    });
    expect(confirm).toHaveBeenCalledTimes(2);
    expect(await screen.findByText(/FAANG preparation was deleted/)).toBeVisible();
    await waitFor(() => {
      expect(selector).toHaveFocus();
    });
  });

  it('offers to reload when applying a template detects a newer roadmap', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    let roadmapReads = 0;
    const tracks = [{ trackKey: 'algorithms', title: 'Algorithms', granted: true }];
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string, init?: RequestInit) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(jsonResponse({ tracks }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          roadmapReads += 1;
          return Promise.resolve(
            jsonResponse({
              version: roadmapReads === 1 ? 4 : 5,
              edges: [],
              nodes: [{ trackKey: 'algorithms', x: 100, y: 100 }],
              startTrackKeys: ['algorithms'],
              endTrackKeys: ['algorithms'],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap-template`) {
          return Promise.resolve(
            jsonResponse(
              {
                type: 'about:blank',
                title: 'Roadmap changed concurrently',
                status: 409,
                code: 'ROADMAP_CONCURRENT_UPDATE',
              },
              409,
            ),
          );
        }
        if (input === '/api/v1/auth/csrf') {
          return Promise.resolve(
            jsonResponse({
              token: 'csrf-value',
              headerName: 'X-CSRF-TOKEN',
              parameterName: '_csrf',
            }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input} ${init?.method ?? 'GET'}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    fireEvent.change(await screen.findByLabelText('Roadmap template'), {
      target: { value: faangTemplate.id },
    });
    fireEvent.click(
      screen.getByRole('button', {
        name: `Apply selected roadmap template to ${learner.displayName}`,
      }),
    );

    const reload = await screen.findByRole('button', { name: 'Reload latest' });
    expect(screen.getByRole('alert')).toHaveTextContent(
      'The roadmap changed elsewhere. Reload it before applying the template.',
    );
    fireEvent.click(reload);
    await waitFor(() => {
      expect(roadmapReads).toBe(2);
    });
    expect(screen.queryByText(/Reload it before applying the template/)).not.toBeInTheDocument();
  });

  it('prevents closing the editor or changing access while a roadmap is saving', async () => {
    let completeSave: ((response: Response) => void) | undefined;
    const pendingSave = new Promise<Response>((resolve) => {
      completeSave = resolve;
    });
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (init?.method === 'PUT') return pendingSave;
        return Promise.resolve(jsonResponse({ edges: [] }));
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after Algorithms' }));
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));

    const close = screen.getByRole('button', { name: /Close roadmap editor for Learner/ });
    const revoke = screen.getByRole('button', { name: /Revoke Algorithms from Learner/ });
    await waitFor(() => {
      expect(close).toBeDisabled();
      expect(revoke).toBeDisabled();
      expect(screen.getByRole('button', { name: 'Undo' })).toBeDisabled();
      expect(screen.getByRole('button', { name: 'Redo' })).toBeDisabled();
      expect(screen.getByRole('button', { name: 'Auto layout' })).toBeDisabled();
      expect(
        within(graph).getByRole('button', { name: 'Start connection from Start' }),
      ).toBeDisabled();
      expect(connectionArrow(graph, 'Algorithms', 'CV')).toHaveAttribute('aria-disabled', 'true');
    });
    const confirmNavigation = vi.spyOn(window, 'confirm');
    fireEvent.click(screen.getByRole('link', { name: 'Blueprint home' }));
    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Roadmap administration' })).toBeVisible();
    });
    expect(confirmNavigation).not.toHaveBeenCalled();

    completeSave?.(jsonResponse({ edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }] }));
    await waitFor(() => {
      expect(close).toBeEnabled();
      expect(revoke).toBeDisabled();
    });
    fireEvent.click(close);
    expect(revoke).toBeEnabled();
  });

  it('allows only one roadmap editor to be open at a time', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner, secondLearner] }));
        }
        if (
          input === `/api/v1/admin/users/${learner.userId}/track-grants` ||
          input === `/api/v1/admin/users/${secondLearner.userId}/track-grants`
        ) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (
          input === `/api/v1/admin/users/${learner.userId}/roadmap` ||
          input === `/api/v1/admin/users/${secondLearner.userId}/roadmap`
        ) {
          return Promise.resolve(
            jsonResponse({ edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }] }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    const firstConfigure = await screen.findByRole('button', {
      name: /Configure roadmap for Learner Example/,
    });
    const secondConfigure = await screen.findByRole('button', {
      name: /Configure roadmap for Second Learner/,
    });
    fireEvent.click(firstConfigure);
    expect(
      await screen.findByRole('heading', { name: 'Roadmap for Learner Example' }),
    ).toBeVisible();
    expect(secondConfigure).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Users' })).toBeDisabled();
    expect(screen.getByLabelText('Search users')).toBeDisabled();

    const graph = screen.getByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(connectionArrow(graph, 'Algorithms', 'CV'));
    expect(secondConfigure).toBeDisabled();

    act(() => {
      queryClient.setQueryData(
        ['admin', 'users', learner.userId, 'track-grants'],
        [
          { trackKey: 'algorithms', title: 'Algorithms', granted: false },
          { trackKey: 'cv', title: 'CV', granted: false },
        ],
      );
    });
    const closeEmptyEditor = await screen.findByRole('button', {
      name: /Close roadmap editor for Learner Example/,
    });
    expect(secondConfigure).toBeDisabled();
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    fireEvent.click(closeEmptyEditor);
    expect(secondConfigure).toBeEnabled();
    fireEvent.click(secondConfigure);
    expect(
      await screen.findByRole('heading', { name: 'Roadmap for Second Learner' }),
    ).toBeVisible();
    expect(
      screen.queryByRole('heading', { name: 'Roadmap for Learner Example' }),
    ).not.toBeInTheDocument();
    act(() => {
      queryClient.setQueriesData({ queryKey: ['admin', 'users'] }, (current) => {
        if (typeof current !== 'object' || current === null || !('users' in current))
          return current;
        return {
          ...current,
          users: [learner, { ...secondLearner, administrator: true }],
        };
      });
    });
    await waitFor(() => {
      expect(
        screen.queryByRole('heading', { name: 'Roadmap for Second Learner' }),
      ).not.toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Administrators' })).toBeEnabled();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Administrators' }));
    expect(screen.getByLabelText('Search administrators')).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Users' })).toBeEnabled();
    expect(screen.queryByRole('button', { name: /Close roadmap editor/ })).not.toBeInTheDocument();
  });

  it('prevents a connection that would create a roadmap cycle', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          return Promise.resolve(
            jsonResponse({
              edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }],
            }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const trackGraph = await screen.findByRole('region', { name: 'Roadmap graph' });
    await within(trackGraph).findByRole('button', {
      name: connectionArrowName('Algorithms', 'CV'),
    });
    fireEvent.click(within(trackGraph).getByRole('button', { name: 'Start connection from CV' }));

    expect(screen.getByText(/Unavailable destinations would duplicate/)).toBeVisible();
    expect(
      within(trackGraph).getByRole('button', { name: 'Place Algorithms after CV' }),
    ).toBeDisabled();
  });

  it('restores focus after a roadmap save retry fails again', async () => {
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        return Promise.resolve(
          init?.method === 'PUT'
            ? new Response(null, { status: 503 })
            : jsonResponse({ edges: [] }),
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after Algorithms' }));
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));
    fireEvent.click(await screen.findByRole('button', { name: 'Try again' }));

    const heading = await screen.findByRole('heading', {
      name: `Roadmap for ${learner.displayName}`,
    });
    await waitFor(() => {
      expect(heading).toHaveFocus();
    });
    expect(screen.getByRole('button', { name: 'Try again' })).toBeVisible();
  });

  it('keeps the roadmap toggle focused and discards draft connections', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          return Promise.resolve(
            jsonResponse({ edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }] }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    const configure = await screen.findByRole('button', { name: /Configure roadmap for Learner/ });
    configure.focus();
    fireEvent.click(configure);
    const close = await screen.findByRole('button', { name: /Close roadmap editor for Learner/ });
    expect(close).toHaveFocus();
    const trackGraph = await screen.findByRole('region', { name: 'Roadmap graph' });
    await within(trackGraph).findByRole('button', {
      name: connectionArrowName('Algorithms', 'CV'),
    });

    fireEvent.click(connectionArrow(trackGraph, 'Algorithms', 'CV'));
    expect(
      within(trackGraph).queryByRole('button', {
        name: connectionArrowName('Algorithms', 'CV'),
      }),
    ).not.toBeInTheDocument();
    const dirtyUnload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(dirtyUnload);
    expect(dirtyUnload.defaultPrevented).toBe(true);
    const confirmNavigation = vi.spyOn(window, 'confirm').mockReturnValue(false);
    fireEvent.click(screen.getByRole('link', { name: 'Blueprint home' }));
    await waitFor(() => {
      expect(confirmNavigation).toHaveBeenCalledWith(
        'Leave this page and discard unsaved roadmap changes?',
      );
    });
    expect(
      screen.getByRole('heading', { name: `Roadmap for ${learner.displayName}` }),
    ).toBeVisible();
    fireEvent.click(screen.getByRole('button', { name: 'Discard' }));
    expect(connectionArrow(trackGraph, 'Algorithms', 'CV')).toBeVisible();
    await waitFor(() => {
      const cleanUnload = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(cleanUnload);
      expect(cleanUnload.defaultPrevented).toBe(false);
    });

    fireEvent.click(close);
    expect(
      screen.queryByRole('heading', { name: `Roadmap for ${learner.displayName}` }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Configure roadmap for Learner/ })).toHaveFocus();
  });

  it('restores focus after the roadmap is retried', async () => {
    let roadmapReads = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [{ trackKey: 'algorithms', title: 'Algorithms', granted: true }],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          roadmapReads += 1;
          return Promise.resolve(
            roadmapReads === 1 ? new Response(null, { status: 503 }) : jsonResponse({ edges: [] }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const alert = await screen.findByRole('alert');
    fireEvent.click(within(alert).getByRole('button', { name: 'Try again' }));

    const heading = await screen.findByRole('heading', {
      name: `Roadmap for ${learner.displayName}`,
    });
    await waitFor(() => {
      expect(heading).toHaveFocus();
    });
    expect(roadmapReads).toBe(2);
  });

  it('routes a connection that skips a stage around intervening cards', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'system-design', title: 'System Design', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          return Promise.resolve(
            jsonResponse({
              edges: [
                { fromTrackKey: 'algorithms', toTrackKey: 'system-design' },
                { fromTrackKey: 'system-design', toTrackKey: 'cv' },
                { fromTrackKey: 'algorithms', toTrackKey: 'cv' },
              ],
            }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const trackGraph = await screen.findByRole('region', { name: 'Roadmap graph' });
    const skipEdge = await within(trackGraph).findByRole('button', {
      name: connectionArrowName('Algorithms', 'CV'),
    });
    expect(skipEdge.getAttribute('d')).toContain(' C ');
  });

  it('reloads a roadmap changed by another administrator and restores focus', async () => {
    let roadmapReads = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'system-design', title: 'System Design', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (init?.method === 'PUT') {
          return Promise.resolve(jsonResponse({ code: 'ROADMAP_CONCURRENT_UPDATE' }, 409));
        }
        roadmapReads += 1;
        return Promise.resolve(
          jsonResponse({
            edges:
              roadmapReads === 1
                ? []
                : [{ fromTrackKey: 'algorithms', toTrackKey: 'system-design' }],
          }),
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Place System Design after Algorithms' }),
    );
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from System Design' }),
    );
    fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after System Design' }));
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));
    fireEvent.click(await screen.findByRole('button', { name: 'Reload latest' }));

    expect(connectionArrow(graph, 'Algorithms', 'System Design')).toBeVisible();
    const heading = screen.getByRole('heading', { name: `Roadmap for ${learner.displayName}` });
    await waitFor(() => {
      expect(heading).toHaveFocus();
    });
    expect(roadmapReads).toBe(2);
  });

  it('refreshes track access instead of retrying a stale roadmap save', async () => {
    let grantReads = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        grantReads += 1;
        return Promise.resolve(
          jsonResponse({
            tracks:
              grantReads === 1
                ? [
                    { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                    { trackKey: 'cv', title: 'CV', granted: true },
                  ]
                : [
                    { trackKey: 'algorithms', title: 'Algorithms', granted: false },
                    { trackKey: 'cv', title: 'CV', granted: false },
                  ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (init?.method === 'PUT') {
          return Promise.resolve(jsonResponse({ code: 'ROADMAP_TRACK_NOT_ACCESSIBLE' }, 400));
        }
        return Promise.resolve(jsonResponse({ edges: [] }));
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after Algorithms' }));
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));

    const refreshedGrant = await screen.findByRole('button', {
      name: /Grant Algorithms to Learner/,
    });
    await waitFor(() => {
      expect(refreshedGrant).toHaveFocus();
    });
    expect(screen.queryByRole('button', { name: 'Try again' })).not.toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Roadmap graph' })).not.toBeInTheDocument();
    expect(grantReads).toBe(2);
  });

  it('keeps the draft when reloading a concurrent update fails', async () => {
    let roadmapReads = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (init?.method === 'PUT') {
          return Promise.resolve(jsonResponse({ code: 'ROADMAP_CONCURRENT_UPDATE' }, 409));
        }
        roadmapReads += 1;
        return Promise.resolve(
          roadmapReads === 1 ? jsonResponse({ edges: [] }) : new Response(null, { status: 503 }),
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after Algorithms' }));
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));
    const reload = await screen.findByRole('button', { name: 'Reload latest' });
    fireEvent.click(reload);

    await waitFor(() => {
      expect(roadmapReads).toBe(2);
    });
    expect(connectionArrow(graph, 'Algorithms', 'CV')).toBeVisible();
    expect(screen.getByRole('button', { name: 'Reload latest' })).toBeVisible();
  });

  it('moves focus to registered users when the roadmap account becomes inactive', async () => {
    let usersReads = 0;
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input.startsWith('/api/v1/admin/users?')) {
        usersReads += 1;
        return Promise.resolve(
          jsonResponse({
            users: [usersReads === 1 ? learner : { ...learner, status: 'SUSPENDED' }],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (init?.method === 'PUT') {
          return Promise.resolve(jsonResponse({ code: 'USER_NOT_ACTIVE' }, 409));
        }
        return Promise.resolve(jsonResponse({ edges: [] }));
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
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(
      within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
    );
    fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after Algorithms' }));
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));

    expect(await screen.findByText('Account suspended')).toBeVisible();
    const usersHeading = screen.getByRole('heading', { name: 'Accounts' });
    await waitFor(() => {
      expect(usersHeading).toHaveFocus();
    });
    expect(usersReads).toBe(2);
  });

  it.each([
    { name: 'roadmap load', failure: 'GET' },
    { name: 'CSRF lookup', failure: 'CSRF' },
    { name: 'roadmap update', failure: 'PUT' },
  ])('retires cached administrator data after a forbidden $name', async ({ failure }) => {
    const fetchMock = vi.fn((input: string, init?: RequestInit) => {
      if (input === '/api/v1/auth/session') {
        return Promise.resolve(
          jsonResponse({
            authenticated: false,
            userId: null,
            status: null,
            administrator: false,
          }),
        );
      }
      if (input.startsWith('/api/v1/admin/users?')) {
        return Promise.resolve(jsonResponse({ users: [learner] }));
      }
      if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
        return Promise.resolve(
          jsonResponse({
            tracks: [
              { trackKey: 'algorithms', title: 'Algorithms', granted: true },
              { trackKey: 'cv', title: 'CV', granted: true },
            ],
          }),
        );
      }
      if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
        if (failure === 'GET' && init?.method === undefined) {
          return Promise.resolve(jsonResponse({ code: 'ADMINISTRATOR_ACCESS_REQUIRED' }, 403));
        }
        if (failure === 'PUT' && init?.method === 'PUT') {
          return Promise.resolve(jsonResponse({ code: 'ADMINISTRATOR_ACCESS_REQUIRED' }, 403));
        }
        return Promise.resolve(jsonResponse({ edges: [] }));
      }
      if (input === '/api/v1/auth/csrf') {
        return Promise.resolve(
          failure === 'CSRF'
            ? new Response(null, { status: 401 })
            : jsonResponse({
                token: 'csrf-value',
                headerName: 'X-CSRF-TOKEN',
                parameterName: '_csrf',
              }),
        );
      }
      return Promise.reject(new Error(`Unexpected request: ${input}`));
    });
    vi.stubGlobal('fetch', fetchMock);

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    if (failure !== 'GET') {
      const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
      fireEvent.click(
        within(graph).getByRole('button', { name: 'Start connection from Algorithms' }),
      );
      fireEvent.click(within(graph).getByRole('button', { name: 'Place CV after Algorithms' }));
      fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));
    }

    expect(
      await screen.findByRole('heading', { name: 'Administrator access required' }),
    ).toBeVisible();
    expect(screen.queryByText(learner.email)).not.toBeInTheDocument();
  });

  it('moves a roadmap card at a changed zoom and persists unscaled coordinates', async () => {
    let savedRoadmap: { nodes?: Array<{ trackKey: string; x: number; y: number }> } = {};
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string, init?: RequestInit) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          if (init?.method === 'PUT') {
            if (typeof init.body !== 'string') throw new Error('Expected a JSON request body');
            savedRoadmap = JSON.parse(init.body) as typeof savedRoadmap;
            return Promise.resolve(jsonResponse(savedRoadmap));
          }
          return Promise.resolve(
            jsonResponse({
              edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }],
              nodes: [
                { trackKey: 'algorithms', x: 50, y: 50 },
                { trackKey: 'cv', x: 500, y: 300 },
              ],
            }),
          );
        }
        if (input === '/api/v1/auth/csrf') {
          return Promise.resolve(
            jsonResponse({
              token: 'csrf-value',
              headerName: 'X-CSRF-TOKEN',
              parameterName: '_csrf',
            }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    fireEvent.click(screen.getByRole('button', { name: 'Zoom in' }));
    const canvas = graph.querySelector<HTMLElement>('.admin-roadmap-canvas');
    if (canvas === null) throw new Error('Expected the roadmap canvas to exist');
    vi.spyOn(canvas, 'getBoundingClientRect').mockReturnValue({
      x: 0,
      y: 0,
      top: 0,
      left: 0,
      right: 1400,
      bottom: 900,
      width: 1400,
      height: 900,
      toJSON: () => ({}),
    });
    const node = within(graph).getByRole('article', { name: 'Algorithms roadmap node' });
    Object.defineProperty(node, 'setPointerCapture', { value: vi.fn() });
    Object.defineProperty(node, 'releasePointerCapture', { value: vi.fn() });
    firePointerEvent(node, 'pointerdown', 87.5, 87.5);
    firePointerEvent(node, 'pointermove', 275, 225);
    firePointerEvent(node, 'pointerup', 275, 225);
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));

    await waitFor(() => {
      expect(savedRoadmap.nodes?.find(({ trackKey }) => trackKey === 'algorithms')).toEqual({
        trackKey: 'algorithms',
        x: 200,
        y: 160,
      });
    });
  });

  it('clamps moved cards to the backend coordinate limit at minimum zoom', async () => {
    let savedRoadmap: { nodes?: Array<{ trackKey: string; x: number; y: number }> } = {};
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string, init?: RequestInit) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          if (init?.method === 'PUT') {
            if (typeof init.body !== 'string') throw new Error('Expected a JSON request body');
            savedRoadmap = JSON.parse(init.body) as typeof savedRoadmap;
            return Promise.resolve(jsonResponse(savedRoadmap));
          }
          return Promise.resolve(
            jsonResponse({
              edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }],
              nodes: [
                { trackKey: 'algorithms', x: 4990, y: 4990 },
                { trackKey: 'cv', x: 500, y: 300 },
              ],
            }),
          );
        }
        if (input === '/api/v1/auth/csrf') {
          return Promise.resolve(
            jsonResponse({
              token: 'csrf-value',
              headerName: 'X-CSRF-TOKEN',
              parameterName: '_csrf',
            }),
          );
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    const graph = await screen.findByRole('region', { name: 'Roadmap graph' });
    const zoomOut = screen.getByRole('button', { name: 'Zoom out' });
    fireEvent.click(zoomOut);
    fireEvent.click(zoomOut);
    fireEvent.click(zoomOut);
    expect(screen.getByText('25%')).toBeVisible();
    const canvas = graph.querySelector<HTMLElement>('.admin-roadmap-canvas');
    if (canvas === null) throw new Error('Expected the roadmap canvas to exist');
    vi.spyOn(canvas, 'getBoundingClientRect').mockReturnValue({
      x: 0,
      y: 0,
      top: 0,
      left: 0,
      right: 1338,
      bottom: 1338,
      width: 1338,
      height: 1338,
      toJSON: () => ({}),
    });
    const node = within(graph).getByRole('article', { name: 'Algorithms roadmap node' });
    Object.defineProperty(node, 'setPointerCapture', { value: vi.fn() });
    Object.defineProperty(node, 'releasePointerCapture', { value: vi.fn() });
    firePointerEvent(node, 'pointerdown', 1250, 1250);
    firePointerEvent(node, 'pointermove', 100_000, 100_000);
    firePointerEvent(node, 'pointerup', 100_000, 100_000);
    fireEvent.click(screen.getByRole('button', { name: /Save roadmap for Learner/ }));

    await waitFor(() => {
      expect(savedRoadmap.nodes?.find(({ trackKey }) => trackKey === 'algorithms')).toEqual({
        trackKey: 'algorithms',
        x: 5000,
        y: 5000,
      });
    });
  });

  it('has no automated accessibility violations with the roadmap editor open', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [learner] }));
        }
        if (input === `/api/v1/admin/users/${learner.userId}/track-grants`) {
          return Promise.resolve(
            jsonResponse({
              tracks: [
                { trackKey: 'algorithms', title: 'Algorithms', granted: true },
                { trackKey: 'cv', title: 'CV', granted: true },
              ],
            }),
          );
        }
        if (input === `/api/v1/admin/users/${learner.userId}/roadmap`) {
          return Promise.resolve(jsonResponse({ edges: [] }));
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: /Configure roadmap for Learner/ }));
    await screen.findByRole('heading', { name: `Roadmap for ${learner.displayName}` });
    const result = await axe.run(document.body, {
      rules: {
        'color-contrast': { enabled: false },
        'link-in-text-block': { enabled: false },
      },
    });

    expect(result.violations.map(({ id }) => id)).toEqual([]);
  });

  it('shows a clear empty state when nobody has registered', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() => Promise.resolve(jsonResponse({ users: [] }))),
    );

    renderPage();

    expect(await screen.findByRole('heading', { name: 'No users yet' })).toBeInTheDocument();
  });

  it('distinguishes a session lookup failure and retries it', async () => {
    let sessionReads = 0;
    vi.stubGlobal(
      'fetch',
      vi.fn((input: string) => {
        if (input === '/api/v1/auth/session') {
          sessionReads += 1;
          return Promise.resolve(
            sessionReads === 1
              ? new Response(null, { status: 503 })
              : jsonResponse({
                  authenticated: true,
                  userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
                  status: 'ACTIVE',
                  administrator: true,
                }),
          );
        }
        if (input.startsWith('/api/v1/admin/users?')) {
          return Promise.resolve(jsonResponse({ users: [] }));
        }
        return Promise.reject(new Error(`Unexpected request: ${input}`));
      }),
    );

    renderUncachedPage();
    const alert = await screen.findByRole('alert');
    expect(
      within(alert).getByRole('heading', { name: 'Could not check administrator access' }),
    ).toBeVisible();
    fireEvent.click(within(alert).getByRole('button', { name: 'Try again' }));

    expect(await screen.findByRole('heading', { name: 'No users yet' })).toBeVisible();
    expect(sessionReads).toBe(2);
  });

  it('explains when the current user is not an administrator', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() =>
        Promise.resolve(
          jsonResponse({
            authenticated: true,
            userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
            status: 'ACTIVE',
            administrator: false,
          }),
        ),
      ),
    );

    renderUncachedPage();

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
