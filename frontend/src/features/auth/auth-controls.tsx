import { Link, useNavigate } from 'react-router';

import { type AccountStatus, useAuthSession, useLogout } from './auth-session';

const statusDestinations: Record<AccountStatus, { readonly label: string; readonly path: string }> =
  {
    ACTIVE: { label: 'Account active', path: '/' },
    PENDING: { label: 'Approval pending', path: '/pending' },
    REJECTED: { label: 'Access unavailable', path: '/access-unavailable' },
    SUSPENDED: { label: 'Access suspended', path: '/access-unavailable' },
  };

export function AuthControls() {
  const navigate = useNavigate();
  const sessionQuery = useAuthSession();
  const logoutMutation = useLogout();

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
      <a className="header-action" href="/oauth2/authorization/google">
        Sign in with Google
      </a>
    );
  }

  const statusDestination = statusDestinations[sessionQuery.data.status];
  const signOut = () => {
    logoutMutation.mutate(undefined, {
      onSuccess: () => {
        void navigate('/');
      },
    });
  };

  return (
    <div className="auth-controls">
      {sessionQuery.data.status === 'ACTIVE' ? (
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
