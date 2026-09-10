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

  it('offers Google login and marks email credentials as unavailable', () => {
    renderRoute('/login');

    expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /continue with google/i })).toHaveAttribute(
      'type',
      'submit',
    );
    expect(screen.getByRole('form', { name: 'Google sign-in' })).toHaveAttribute(
      'action',
      '/oauth2/authorization/google',
    );
    expect(screen.getByRole('form', { name: 'Google sign-in' })).toHaveAttribute('method', 'get');
    const rememberMe = screen.getByRole('checkbox', { name: 'Remember me' });
    expect(rememberMe).toHaveAttribute('name', 'remember-me');
    expect(rememberMe).toHaveAttribute('value', 'true');
    expect(rememberMe).not.toBeChecked();
    expect(screen.getByRole('heading', { name: 'Email and password' })).toBeInTheDocument();
    expect(screen.getByText('Coming soon.')).toBeInTheDocument();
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
    expect(screen.getByRole('heading', { name: 'Sign-in' })).toBeInTheDocument();
    expect(screen.getByText('Google')).toBeInTheDocument();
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
