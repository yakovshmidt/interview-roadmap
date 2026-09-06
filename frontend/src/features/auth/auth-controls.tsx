import { useEffect } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Link, NavLink, useNavigate } from 'react-router';

import { useAuthSession, useLogout } from './auth-session';
import { LearnerTracksApiError, useLearnerTracks } from '../catalog/learner-tracks';

const accountNavigationClass = ({ isActive }: { readonly isActive: boolean }) =>
  `header-link account-navigation-link${isActive ? ' is-active' : ''}`;

export function AuthControls() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const sessionQuery = useAuthSession();
  const logoutMutation = useLogout();
  const activeLearnerId =
    sessionQuery.data?.authenticated === true && sessionQuery.data.status === 'ACTIVE'
      ? sessionQuery.data.userId
      : null;
  const learnerTracksQuery = useLearnerTracks(
    activeLearnerId,
    activeLearnerId !== null && sessionQuery.data?.administrator !== true,
  );
  const authorizationFailed =
    learnerTracksQuery.error instanceof LearnerTracksApiError &&
    (learnerTracksQuery.error.status === 401 || learnerTracksQuery.error.status === 403);

  useEffect(() => {
    if (authorizationFailed) {
      void queryClient.invalidateQueries({ queryKey: ['session'], exact: true });
    }
  }, [authorizationFailed, queryClient]);

  if (sessionQuery.isPending) {
    return <span className="auth-status">Checking access…</span>;
  }

  if (sessionQuery.isError) {
    return (
      <button className="header-action" type="button" onClick={() => void sessionQuery.refetch()}>
        Retry session check
      </button>
    );
  }

  if (!sessionQuery.data.authenticated) {
    return (
      <Link className="header-action" to="/login">
        Login
      </Link>
    );
  }

  const showRoadmap =
    sessionQuery.data.administrator ||
    (learnerTracksQuery.isSuccess && learnerTracksQuery.data.length > 0);
  const signOut = () => {
    logoutMutation.mutate(undefined, {
      onSuccess: () => {
        void navigate('/');
      },
    });
  };

  return (
    <div className="auth-controls">
      {showRoadmap ? (
        <NavLink
          className={({ isActive }) =>
            `${accountNavigationClass({ isActive })} roadmap-navigation-link`
          }
          end
          to="/roadmap"
        >
          Preparation Track
        </NavLink>
      ) : null}
      {learnerTracksQuery.isError && !authorizationFailed ? (
        <button
          className="header-action roadmap-access-retry"
          type="button"
          onClick={() => void learnerTracksQuery.refetch()}
        >
          Retry roadmap access
        </button>
      ) : null}
      {sessionQuery.data.administrator ? (
        <NavLink className={accountNavigationClass} end to="/admin/users">
          Admin
        </NavLink>
      ) : null}
      {sessionQuery.data.status === 'SUSPENDED' ? (
        <Link className="auth-status" to="/access-unavailable">
          Access suspended
        </Link>
      ) : null}
      <details className="account-menu">
        <summary aria-label="Account menu">
          <svg aria-hidden="true" viewBox="0 0 24 24">
            <circle cx="12" cy="8" r="3.25" />
            <path d="M5.75 19c.65-3.1 2.73-4.75 6.25-4.75S17.6 15.9 18.25 19" />
          </svg>
        </summary>
        <div className="account-menu-panel">
          <Link to="/account">My account</Link>
          <button
            type="button"
            aria-label={logoutMutation.isPending ? 'Signing out' : 'Sign out'}
            disabled={logoutMutation.isPending}
            onClick={signOut}
          >
            {logoutMutation.isPending ? 'Signing out…' : 'Sign out'}
          </button>
          {logoutMutation.isError ? (
            <span className="auth-error" role="alert">
              Sign out failed. Try again.
            </span>
          ) : null}
        </div>
      </details>
    </div>
  );
}
