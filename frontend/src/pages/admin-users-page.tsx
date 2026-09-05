import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';

import { SiteHeader } from '../components/site-header';
import {
  AdminUsersApiError,
  type AdminUser,
  type TrackGrantInput,
  type UserDecision,
  useActiveUsers,
  usePendingUsers,
  useTrackGrantMutation,
  useTrackGrantOptions,
  useUserDecision,
} from '../features/admin/users/admin-users';
import { useDocumentTitle } from '../features/navigation/use-document-title';

const registrationDate = new Intl.DateTimeFormat('en-GB', {
  dateStyle: 'medium',
  timeStyle: 'short',
});

function isAccessDenied(error: Error): boolean {
  return error instanceof AdminUsersApiError && (error.status === 401 || error.status === 403);
}

export function AdminUsersPage() {
  useDocumentTitle('User administration | Interview Roadmap');

  const usersQuery = usePendingUsers();
  const decisionMutation = useUserDecision();
  const [announcement, setAnnouncement] = useState('');
  const firstActionByUser = useRef(new Map<string, HTMLButtonElement>());
  const emptyStateHeading = useRef<HTMLHeadingElement>(null);
  const accessDenied = usersQuery.isError && isAccessDenied(usersQuery.error);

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
          <h1 tabIndex={-1}>Users</h1>
          <p>Review registrations and manage access to complete interview tracks.</p>
        </header>

        <p className="visually-hidden" aria-live="polite">
          {announcement}
        </p>

        <section className="admin-users-section" aria-labelledby="pending-users-heading">
          <header>
            <h2 id="pending-users-heading">Pending users</h2>
            <p>Approve or reject people who signed in with Google.</p>
          </header>
          {usersQuery.isPending ? (
            <div className="admin-state" aria-busy="true">
              Loading pending users…
            </div>
          ) : usersQuery.isError ? (
            <AdminUsersError error={usersQuery.error} retry={() => void usersQuery.refetch()} />
          ) : usersQuery.data.length === 0 ? (
            <div className="admin-state">
              <h3 ref={emptyStateHeading} tabIndex={-1}>
                No pending users
              </h3>
              <p>New registrations will appear here.</p>
            </div>
          ) : (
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
                      <h3>{user.displayName}</h3>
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
          )}
        </section>

        {accessDenied ? null : <ActiveUsersSection />}
      </main>
    </>
  );
}

function ActiveUsersSection() {
  const usersQuery = useActiveUsers();
  const accessDenied = usersQuery.isError && isAccessDenied(usersQuery.error);

  return (
    <section className="admin-users-section" aria-labelledby="active-users-heading">
      <header>
        <p className="article-kicker">Track access</p>
        <h2 id="active-users-heading" tabIndex={-1}>
          Active learners
        </h2>
        <p>Grant or revoke complete interview-preparation tracks.</p>
      </header>

      {usersQuery.isPending ? (
        <div className="admin-state" aria-busy="true">
          Loading active learners…
        </div>
      ) : usersQuery.isError ? (
        <div className="admin-state" role="alert">
          <h3>{accessDenied ? 'Administrator access required' : 'Active learners unavailable'}</h3>
          <p>
            {accessDenied
              ? 'Sign in with an active administrator account to manage track access.'
              : 'The server could not load active learners.'}
          </p>
          {accessDenied ? null : (
            <button type="button" onClick={() => void usersQuery.refetch()}>
              Try again
            </button>
          )}
        </div>
      ) : usersQuery.data.length === 0 ? (
        <div className="admin-state">
          <h3>No active learners</h3>
          <p>Approved users will appear here.</p>
        </div>
      ) : (
        <div className="admin-user-list">
          {usersQuery.data.map((user) => (
            <article className="admin-user admin-active-user" key={user.userId}>
              <div className="admin-user-identity">
                <h3>{user.displayName}</h3>
                <a href={`mailto:${user.email}`}>{user.email}</a>
              </div>
              <TrackGrantControls user={user} />
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

function TrackGrantControls({ user }: { readonly user: AdminUser }) {
  const optionsQuery = useTrackGrantOptions(user.userId);
  const mutation = useTrackGrantMutation(user.userId);
  const [announcement, setAnnouncement] = useState('');
  const focusAfterTrackRefresh = useRef(false);
  const emptyState = useRef<HTMLParagraphElement>(null);
  const trackAccess = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (focusAfterTrackRefresh.current && optionsQuery.isSuccess) {
      const remainingAction = trackAccess.current?.querySelector<HTMLButtonElement>('button');
      (remainingAction ?? emptyState.current)?.focus();
      focusAfterTrackRefresh.current = false;
    }
  }, [optionsQuery.data, optionsQuery.isSuccess]);

  const changeGrant = (input: TrackGrantInput) => {
    if (
      !input.granted &&
      !window.confirm(`Revoke ${input.title} from ${user.displayName} (${user.email})?`)
    ) {
      return;
    }
    setAnnouncement('');
    mutation.mutate(input, {
      onSuccess: () => {
        setAnnouncement(
          `${input.title} was ${input.granted ? 'granted to' : 'revoked from'} ${user.displayName} (${user.email}).`,
        );
      },
      onError: (error) => {
        if (error instanceof AdminUsersApiError) {
          if (error.status === 404) {
            focusAfterTrackRefresh.current = true;
          } else if (error.status === 409) {
            window.requestAnimationFrame(() => {
              document.querySelector<HTMLElement>('#active-users-heading')?.focus();
            });
          }
        }
      },
    });
  };

  if (optionsQuery.isPending) {
    return (
      <div className="admin-track-state" aria-busy="true">
        Loading tracks…
      </div>
    );
  }
  if (optionsQuery.isError) {
    return (
      <div className="admin-inline-error" role="alert">
        <span>Could not load track access.</span>
        <button type="button" onClick={() => void optionsQuery.refetch()}>
          Try again
        </button>
      </div>
    );
  }
  if (optionsQuery.data.length === 0) {
    return (
      <p className="admin-track-state" ref={emptyState} tabIndex={-1}>
        No active tracks are available.
      </p>
    );
  }

  return (
    <div
      className="admin-track-access"
      ref={trackAccess}
      aria-label={`Track access for ${user.displayName}, ${user.email}`}
    >
      <span className="visually-hidden" aria-live="polite">
        {announcement}
      </span>
      {optionsQuery.data.map((option) => {
        const isCurrentMutation =
          mutation.isPending && mutation.variables.trackKey === option.trackKey;
        const input = {
          userId: user.userId,
          trackKey: option.trackKey,
          title: option.title,
          granted: !option.granted,
        } satisfies TrackGrantInput;
        return (
          <div className="admin-track-option" key={option.trackKey}>
            <div>
              <strong>{option.title}</strong>
              <span>{option.granted ? 'Granted' : 'Not granted'}</span>
            </div>
            <button
              className={`admin-action ${option.granted ? 'admin-action-secondary' : 'admin-action-primary'}`}
              type="button"
              disabled={mutation.isPending}
              aria-label={`${option.granted ? 'Revoke' : 'Grant'} ${option.title} ${option.granted ? 'from' : 'to'} ${user.displayName}, ${user.email}`}
              onClick={() => {
                changeGrant(input);
              }}
            >
              {isCurrentMutation
                ? input.granted
                  ? 'Granting…'
                  : 'Revoking…'
                : input.granted
                  ? 'Grant'
                  : 'Revoke'}
            </button>
          </div>
        );
      })}
      {mutation.isError &&
      mutation.error instanceof AdminUsersApiError &&
      (mutation.error.status === 404 || mutation.error.status === 409) ? (
        <div className="admin-inline-status" role="status">
          {mutation.error.status === 409
            ? `The account for ${user.displayName} (${user.email}) changed. Active learners were refreshed.`
            : `Available tracks for ${user.displayName} (${user.email}) changed and were refreshed.`}
        </div>
      ) : mutation.isError ? (
        <div className="admin-inline-error" role="alert">
          <span>
            Could not update {mutation.variables.title} for {user.displayName} ({user.email}).
          </span>
          <button
            type="button"
            aria-label={`Try updating ${mutation.variables.title} for ${user.displayName}, ${user.email} again`}
            onClick={() => {
              changeGrant(mutation.variables);
            }}
          >
            Try again
          </button>
        </div>
      ) : null}
    </div>
  );
}

function AdminUsersError({ error, retry }: { readonly error: Error; readonly retry: () => void }) {
  const accessDenied = isAccessDenied(error);

  return (
    <section className="admin-state" role="alert">
      <h3>{accessDenied ? 'Administrator access required' : 'Pending users unavailable'}</h3>
      <p>
        {accessDenied
          ? 'Sign in with an active administrator account to use this page.'
          : 'The server could not load pending users.'}
      </p>
      {accessDenied ? (
        <Link to="/">Return to Blueprint home</Link>
      ) : (
        <button type="button" onClick={retry}>
          Try again
        </button>
      )}
    </section>
  );
}
