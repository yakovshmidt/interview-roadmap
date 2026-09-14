import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { appRoutes } from '../app/router';
import { queryClient } from '../app/query-client';

describe('authentication status pages', () => {
  beforeEach(() => {
    queryClient.clear();
    queryClient.setQueryData(['session'], {
      authenticated: false,
      userId: null,
      status: null,
      administrator: false,
    });
  });

  afterEach(() => {
    cleanup();
    queryClient.clear();
    vi.unstubAllGlobals();
  });

  it('offers local sign-in, Google, and disabled future providers', () => {
    renderRoute('/login');

    expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument();
    expect(screen.getByLabelText('Username or email')).toHaveAttribute('autocomplete', 'username');
    expect(screen.getByLabelText('Password')).toHaveAttribute('autocomplete', 'current-password');
    expect(
      screen.getByRole('button', { name: /continue with google/i }).closest('form'),
    ).toHaveAttribute('action', '/oauth2/authorization/google');
    const rememberMe = screen.getByRole('checkbox', { name: 'Remember me' });
    expect(rememberMe).toHaveAttribute('name', 'remember-me');
    expect(rememberMe).toHaveAttribute('value', 'true');
    expect(rememberMe).not.toBeChecked();
    fireEvent.click(rememberMe);
    const googleForm = screen
      .getByRole('button', { name: /continue with google/i })
      .closest('form');
    expect(googleForm?.querySelector('input[name="remember-me"]')).toHaveValue('true');
    expect(screen.getByRole('button', { name: /github sign-in.*coming soon/i })).toBeDisabled();
    expect(screen.getByRole('button', { name: /apple sign-in.*coming soon/i })).toBeDisabled();
    expect(screen.getByRole('button', { name: /linkedin sign-in.*coming soon/i })).toBeDisabled();
  });

  it('switches to registration and validates matching passwords before requesting the API', () => {
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    renderRoute('/login');

    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));
    expect(screen.getByRole('heading', { name: 'Create account' })).toBeInTheDocument();
    expect(screen.getByLabelText('Username')).toHaveFocus();
    fireEvent.change(screen.getByLabelText('Username'), { target: { value: 'roadmap.user' } });
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'user@example.com' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'long-password-1' } });
    fireEvent.change(screen.getByLabelText('Confirm password'), {
      target: { value: 'long-pass' },
    });
    expect(screen.queryByText('Passwords do not match.')).not.toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('Confirm password'), {
      target: { value: 'long-password-1' },
    });
    expect(screen.getByRole('status')).toHaveTextContent('Passwords match.');
    fireEvent.change(screen.getByLabelText('Confirm password'), {
      target: { value: 'long-password-2' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Passwords do not match.');
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('registers, signs in, and updates the shared session', async () => {
    const session = {
      authenticated: true,
      userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
      status: 'ACTIVE',
      administrator: false,
    };
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ token: 'csrf-one', headerName: 'X-CSRF-TOKEN' }))
      .mockResolvedValueOnce(new Response(null, { status: 201 }))
      .mockResolvedValueOnce(jsonResponse({ token: 'csrf-two', headerName: 'X-CSRF-TOKEN' }))
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(jsonResponse(session));
    vi.stubGlobal('fetch', fetchMock);
    renderRoute('/login');

    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));
    fireEvent.change(screen.getByLabelText('Username'), { target: { value: 'roadmap.user' } });
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'user@example.com' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'long-password-1' } });
    fireEvent.change(screen.getByLabelText('Confirm password'), {
      target: { value: 'long-password-1' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledTimes(5);
    });
    const registrationRequest = fetchMock.mock.calls[1]?.[1] as RequestInit | undefined;
    const registrationBody = registrationRequest?.body;
    expect(typeof registrationBody).toBe('string');
    if (typeof registrationBody !== 'string') {
      throw new Error('Expected a JSON registration body');
    }
    expect(JSON.parse(registrationBody)).toEqual({
      username: 'roadmap.user',
      email: 'user@example.com',
      password: 'long-password-1',
      confirmPassword: 'long-password-1',
    });
    expect(queryClient.getQueryData(['session'])).toEqual(session);
  });

  it('signs in locally with remember me', async () => {
    const session = {
      authenticated: true,
      userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
      status: 'ACTIVE',
      administrator: false,
    };
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ token: 'csrf', headerName: 'X-XSRF-TOKEN' }))
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(jsonResponse(session));
    vi.stubGlobal('fetch', fetchMock);
    renderRoute('/login');

    fireEvent.change(screen.getByLabelText('Username or email'), {
      target: { value: 'roadmap.user' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'long-password-1' },
    });
    fireEvent.click(screen.getByRole('checkbox', { name: 'Remember me' }));
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledTimes(3);
    });
    const loginRequest = fetchMock.mock.calls[1]?.[1] as RequestInit | undefined;
    const loginBody = loginRequest?.body;
    expect(loginBody).toBeInstanceOf(URLSearchParams);
    expect((loginBody as URLSearchParams).get('remember-me')).toBe('true');
    expect(queryClient.getQueryData(['session'])).toEqual(session);
  });

  it('shows a generic local credential failure', async () => {
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(jsonResponse({ token: 'csrf', headerName: 'X-XSRF-TOKEN' }))
        .mockResolvedValueOnce(new Response(null, { status: 401 })),
    );
    renderRoute('/login');

    fireEvent.change(screen.getByLabelText('Username or email'), {
      target: { value: 'unknown.user' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'incorrect-password' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Incorrect username, email, or password.',
    );
  });

  it('routes a suspended local account away from the learning area', async () => {
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(jsonResponse({ token: 'csrf', headerName: 'X-XSRF-TOKEN' }))
        .mockResolvedValueOnce(new Response(null, { status: 204 }))
        .mockResolvedValueOnce(
          jsonResponse({
            authenticated: true,
            userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
            status: 'SUSPENDED',
            administrator: false,
          }),
        ),
    );
    renderRoute('/login');

    fireEvent.change(screen.getByLabelText('Username or email'), {
      target: { value: 'suspended.user' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'correct-password' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByRole('heading', { name: 'Account suspended' })).toBeInTheDocument();
  });

  it('recovers when the account was created but automatic sign-in fails', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ token: 'csrf-one', headerName: 'X-XSRF-TOKEN' }))
      .mockResolvedValueOnce(new Response(null, { status: 201 }))
      .mockResolvedValueOnce(jsonResponse({ token: 'csrf-two', headerName: 'X-XSRF-TOKEN' }))
      .mockResolvedValueOnce(new Response(null, { status: 503 }));
    vi.stubGlobal('fetch', fetchMock);
    renderRoute('/login');

    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));
    fireEvent.change(screen.getByLabelText('Username'), { target: { value: 'roadmap.user' } });
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'user@example.com' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'long-password-1' } });
    fireEvent.change(screen.getByLabelText('Confirm password'), {
      target: { value: 'long-password-1' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));

    expect(
      await screen.findByText('Account created. Sign in with your new password to continue.'),
    ).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument();
    expect(screen.getByLabelText('Username or email')).toHaveValue('roadmap.user');
    expect(screen.getByLabelText('Username or email')).toHaveFocus();
  });

  it('shows the current sign-in method on the authenticated account page', () => {
    queryClient.setQueryData(['session'], {
      authenticated: true,
      userId: '4d5ec96c-5c8e-4e2c-a985-646f40337921',
      status: 'ACTIVE',
      administrator: false,
    });

    renderRoute('/account');

    expect(screen.getByRole('heading', { name: 'Account' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Security' })).toBeInTheDocument();
    expect(screen.getByText('Your sign-in session is active.')).toBeInTheDocument();
  });

  it('shows a retry-safe message when Google sign-in fails', () => {
    renderRoute('/login-error');

    expect(
      screen.getByRole('heading', { name: 'Google sign-in did not complete.' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Try Google sign-in again' })).toHaveAttribute(
      'href',
      '/oauth2/authorization/google',
    );
    expect(screen.queryByText(/sensitive-provider-error/i)).not.toBeInTheDocument();
  });

  it('keeps suspended accounts out of the learning area', () => {
    renderRoute('/access-unavailable');

    expect(
      screen.getByRole('heading', {
        name: 'Account suspended',
      }),
    ).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /public roadmap/i })).not.toBeInTheDocument();
    expect(screen.getByText('Ask an administrator to restore your access.')).toBeInTheDocument();
  });
});

function renderRoute(path: string) {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] });
  return render(<RouterProvider router={router} />);
}

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}
