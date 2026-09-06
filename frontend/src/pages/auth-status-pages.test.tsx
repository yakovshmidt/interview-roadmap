import { cleanup, render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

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
  });

  it('offers compact Google login and explains the next credentials step', () => {
    renderRoute('/login');

    expect(screen.getByRole('heading', { name: 'Welcome back.' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /continue with google/i })).toHaveAttribute(
      'href',
      '/oauth2/authorization/google',
    );
    expect(screen.getByRole('heading', { name: 'Email and password' })).toBeInTheDocument();
    expect(screen.getByText(/password recovery, and Remember me/)).toBeInTheDocument();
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
    expect(screen.getByText('Your account currently uses Google sign-in.')).toBeInTheDocument();
  });

  it('shows a retry-safe message when Google sign-in fails', () => {
    renderRoute('/login-error');

    expect(
      screen.getByRole('heading', { name: 'Google sign-in did not complete.' }),
    ).toBeInTheDocument();
    expect(screen.queryByText(/sensitive-provider-error/i)).not.toBeInTheDocument();
  });

  it('keeps suspended accounts out of the learning area', () => {
    renderRoute('/access-unavailable');

    expect(
      screen.getByRole('heading', {
        name: 'This account cannot access the learning area.',
      }),
    ).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /public roadmap/i })).not.toBeInTheDocument();
    expect(screen.getByText(/sign out to return/i)).toBeInTheDocument();
  });
});

function renderRoute(path: string) {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] });
  return render(<RouterProvider router={router} />);
}
