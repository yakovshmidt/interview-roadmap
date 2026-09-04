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

  it('explains that a pending account is waiting for approval', () => {
    renderRoute('/pending');

    expect(
      screen.getByRole('heading', { name: 'Your account is waiting for approval.' }),
    ).toBeInTheDocument();
    expect(screen.getByText(/administrator approves your account/i)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /public roadmap/i })).not.toBeInTheDocument();
    expect(screen.getByText(/sign out to return/i)).toBeInTheDocument();
  });

  it('offers Google login and marks credentials as coming soon', () => {
    renderRoute('/login');

    expect(screen.getByRole('heading', { name: 'Login' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /continue with google/i })).toHaveAttribute(
      'href',
      '/oauth2/authorization/google',
    );
    expect(screen.getByRole('button', { name: /email and password.*coming soon/i })).toBeDisabled();
  });

  it('shows a retry-safe message when Google sign-in fails', () => {
    renderRoute('/login-error');

    expect(
      screen.getByRole('heading', { name: 'Google sign-in did not complete.' }),
    ).toBeInTheDocument();
    expect(screen.queryByText(/sensitive-provider-error/i)).not.toBeInTheDocument();
  });

  it('keeps rejected or suspended accounts out of the learning area', () => {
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
