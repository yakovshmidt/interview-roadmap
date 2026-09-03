import { useRef, useState } from 'react';
import { Link } from 'react-router';

import { SiteHeader } from '../components/site-header';
import {
  AdminUsersApiError,
  type AdminUser,
  type UserDecision,
  usePendingUsers,
  useUserDecision,
} from '../features/admin/users/admin-users';
import { useDocumentTitle } from '../features/navigation/use-document-title';

const registrationDate = new Intl.DateTimeFormat('en-GB', {
  dateStyle: 'medium',
  timeStyle: 'short',
});

export function AdminUsersPage() {
  useDocumentTitle('Pending users | Interview Roadmap');

  const usersQuery = usePendingUsers();
  const decisionMutation = useUserDecision();
  const [announcement, setAnnouncement] = useState('');
  const firstActionByUser = useRef(new Map<string, HTMLButtonElement>());
  const emptyStateHeading = useRef<HTMLHeadingElement>(null);

  const focusAfterListUpdate = (preferredUserId: string | undefined) => {
    window.requestAnimationFrame(() => {
      const preferredAction =
        preferredUserId === undefined ? undefined : firstActionByUser.current.get(preferredUserId);
      const remainingAction = preferredAction ?? firstActionByUser.current.values().next().value;
      if (remainingAction === undefined) {
        emptyStateHeading.current?.focus();
      } else {
        remainingAction.focus();
      }
    });
  };

  const decide = (user: AdminUser, decision: UserDecision) => {
    const action = decision === 'approve' ? 'Approve' : 'Reject';
    if (!window.confirm(`${action} access for ${user.displayName} (${user.email})?`)) {
      return;
    }

    const users = usersQuery.data ?? [];
    const currentIndex = users.findIndex((candidate) => candidate.userId === user.userId);
    const nextUser = users[currentIndex + 1] ?? users[currentIndex - 1];

    setAnnouncement('');
    decisionMutation.mutate(
      { userId: user.userId, decision },
      {
        onSuccess: () => {
          setAnnouncement(
            `${user.displayName} was ${decision === 'approve' ? 'approved' : 'rejected'}.`,
          );
          focusAfterListUpdate(nextUser?.userId);
        },
        onError: (error) => {
          if (error instanceof AdminUsersApiError && error.status === 409) {
            focusAfterListUpdate(nextUser?.userId);
          }
        },
      },
    );
  };

  return (
    <>
      <SiteHeader />
      <main className="admin-page">
        <header className="admin-page-heading">
          <p className="article-kicker">Administration</p>
          <h1 tabIndex={-1}>Pending users</h1>
          <p>Approve or reject people who signed in with Google.</p>
        </header>

        <p className="visually-hidden" aria-live="polite">
          {announcement}
        </p>

        {usersQuery.isPending ? (
          <section className="admin-state" aria-busy="true">
            Loading pending users…
          </section>
        ) : usersQuery.isError ? (
          <AdminUsersError error={usersQuery.error} retry={() => void usersQuery.refetch()} />
        ) : usersQuery.data.length === 0 ? (
          <section className="admin-state">
            <h2 ref={emptyStateHeading} tabIndex={-1}>
              No pending users
            </h2>
            <p>New registrations will appear here.</p>
          </section>
        ) : (
          <section aria-label="Pending user accounts">
            <div className="admin-user-list">
              {usersQuery.data.map((user) => {
                const isCurrentMutation =
                  decisionMutation.isPending && decisionMutation.variables.userId === user.userId;
                const failedDecision =
                  decisionMutation.isError && decisionMutation.variables.userId === user.userId
                    ? decisionMutation.variables.decision
                    : undefined;

                return (
                  <article className="admin-user" key={user.userId}>
                    <div className="admin-user-identity">
                      <h2>{user.displayName}</h2>
                      <a href={`mailto:${user.email}`}>{user.email}</a>
                      <p>Registered {registrationDate.format(new Date(user.createdAt))}</p>
                    </div>
                    <div
                      className="admin-user-actions"
                      aria-label={`Actions for ${user.displayName}, ${user.email}`}
                    >
                      <button
                        ref={(button) => {
                          if (button === null) {
                            firstActionByUser.current.delete(user.userId);
                          } else {
                            firstActionByUser.current.set(user.userId, button);
                          }
                        }}
                        className="admin-action admin-action-secondary"
                        type="button"
                        aria-label={`Reject ${user.displayName}, ${user.email}`}
                        disabled={decisionMutation.isPending}
                        onClick={() => {
                          decide(user, 'reject');
                        }}
                      >
                        {isCurrentMutation && decisionMutation.variables.decision === 'reject'
                          ? 'Rejecting…'
                          : 'Reject'}
                      </button>
                      <button
                        className="admin-action admin-action-primary"
                        type="button"
                        aria-label={`Approve ${user.displayName}, ${user.email}`}
                        disabled={decisionMutation.isPending}
                        onClick={() => {
                          decide(user, 'approve');
                        }}
                      >
                        {isCurrentMutation && decisionMutation.variables.decision === 'approve'
                          ? 'Approving…'
                          : 'Approve'}
                      </button>
                    </div>
                    {failedDecision === undefined ? null : (
                      <div className="admin-inline-error" role="alert">
                        <span>
                          Could not {failedDecision} {user.displayName} ({user.email}).
                        </span>
                        <button
                          type="button"
                          onClick={() => {
                            decide(user, failedDecision);
                          }}
                        >
                          Try again
                        </button>
                      </div>
                    )}
                  </article>
                );
              })}
            </div>
          </section>
        )}
      </main>
    </>
  );
}

function AdminUsersError({ error, retry }: { readonly error: Error; readonly retry: () => void }) {
  const accessDenied =
    error instanceof AdminUsersApiError && (error.status === 401 || error.status === 403);

  return (
    <section className="admin-state" role="alert">
      <h2>{accessDenied ? 'Administrator access required' : 'Pending users unavailable'}</h2>
      <p>
        {accessDenied
          ? 'Sign in with an active administrator account to use this page.'
          : 'The server could not load pending users.'}
      </p>
      {accessDenied ? (
        <Link to="/">Return to the roadmap</Link>
      ) : (
        <button type="button" onClick={retry}>
          Try again
        </button>
      )}
    </section>
  );
}
