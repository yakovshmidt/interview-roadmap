import { useEffect } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router';

import { type AccountStatus, useAuthSession, useLogout } from './auth-session';
import { LearnerTracksApiError, useLearnerTracks } from '../catalog/learner-tracks';

const statusDestinations: Record<AccountStatus, { readonly label: string; readonly path: string }> =
  {
    ACTIVE: { label: 'Account active', path: '/' },
    PENDING: { label: 'Approval pending', path: '/pending' },
    REJECTED: { label: 'Access unavailable', path: '/access-unavailable' },
    SUSPENDED: { label: 'Access suspended', path: '/access-unavailable' },
  };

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

  const statusDestination = statusDestinations[sessionQuery.data.status];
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
        <Link className="header-link roadmap-navigation-link" to="/roadmap">
          My Roadmap
        </Link>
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
        <Link className="admin-navigation-link" to="/admin/users">
          Admin
        </Link>
      ) : null}
      <Link className="auth-status" to={statusDestination.path}>
        {statusDestination.label}
      </Link>
      <button
        className="header-action"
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
  );
}
