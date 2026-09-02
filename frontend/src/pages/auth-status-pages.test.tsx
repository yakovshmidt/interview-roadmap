import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { describe, expect, it } from 'vitest';

import { appRoutes } from '../app/router';

describe('authentication status pages', () => {
  it('explains that a pending account is waiting for approval', () => {
    renderRoute('/pending');

    expect(
      screen.getByRole('heading', { name: 'Your account is waiting for approval.' }),
    ).toBeInTheDocument();
    expect(screen.getByText(/administrator approves your account/i)).toBeInTheDocument();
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
  });
});

function renderRoute(path: string) {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] });
  return render(<RouterProvider router={router} />);
}
