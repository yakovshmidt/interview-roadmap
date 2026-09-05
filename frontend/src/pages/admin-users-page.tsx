import { useEffect, useRef, useState } from 'react';

import { SiteHeader } from '../components/site-header';
import {
  AdminUsersApiError,
  type AdminUser,
  type TrackGrantInput,
  useTrackGrantMutation,
  useTrackGrantOptions,
  useUsers,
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
  useDocumentTitle('User administration | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="admin-page">
        <header className="admin-page-heading">
          <p className="article-kicker">Administration</p>
          <h1 tabIndex={-1}>Users</h1>
          <p>Find registered users and manage access to complete interview tracks.</p>
        </header>
        <UsersSection />
      </main>
    </>
  );
}

function UsersSection() {
  const usersQuery = useUsers();
  const [search, setSearch] = useState('');
  const focusAfterRetry = useRef(false);
  const firstUserHeading = useRef<HTMLHeadingElement>(null);
  const emptyUsersHeading = useRef<HTMLHeadingElement>(null);
  const accessDenied = usersQuery.isError && isAccessDenied(usersQuery.error);
  const normalizedSearch = search.trim().toLocaleLowerCase();
  const visibleUsers =
    usersQuery.data?.filter(
      (user) =>
        normalizedSearch === '' ||
        user.displayName.toLocaleLowerCase().includes(normalizedSearch) ||
        user.email.toLocaleLowerCase().includes(normalizedSearch),
    ) ?? [];

  useEffect(() => {
    if (focusAfterRetry.current && usersQuery.isSuccess) {
      (firstUserHeading.current ?? emptyUsersHeading.current)?.focus();
      focusAfterRetry.current = false;
    }
  }, [usersQuery.data, usersQuery.isSuccess]);

  return (
    <section className="admin-users-section" aria-labelledby="users-heading">
      <header>
        <p className="article-kicker">Track access</p>
        <h2 id="users-heading" tabIndex={-1}>
          Registered users
        </h2>
        <p>Grant or revoke complete interview-preparation tracks.</p>
      </header>

      {usersQuery.isSuccess && usersQuery.data.length > 0 ? (
        <>
          <label className="admin-user-search" htmlFor="admin-user-search">
            <span>Search users</span>
            <input
              id="admin-user-search"
              aria-label="Search users"
              type="search"
              value={search}
              placeholder="Name or email"
              onChange={(event) => {
                setSearch(event.target.value);
              }}
            />
          </label>
          <p className="admin-search-status" role="status" aria-live="polite">
            {visibleUsers.length} of {usersQuery.data.length}{' '}
            {usersQuery.data.length === 1 ? 'user' : 'users'} shown
          </p>
        </>
      ) : null}

      {usersQuery.isPending ? (
        <div className="admin-state" aria-busy="true">
          Loading registered users…
        </div>
      ) : usersQuery.isError ? (
        <div className="admin-state" role="alert">
          <h3>{accessDenied ? 'Administrator access required' : 'Registered users unavailable'}</h3>
          <p>
            {accessDenied
              ? 'Sign in with an active administrator account to manage track access.'
              : 'The server could not load registered users.'}
          </p>
          {accessDenied ? null : (
            <button
              type="button"
              onClick={() => {
                focusAfterRetry.current = true;
                void usersQuery.refetch();
              }}
            >
              Try again
            </button>
          )}
        </div>
      ) : usersQuery.data.length === 0 ? (
        <div className="admin-state">
          <h3 ref={emptyUsersHeading} tabIndex={-1}>
            No registered users
          </h3>
          <p>People will appear here after their first Google sign-in.</p>
        </div>
      ) : visibleUsers.length === 0 ? (
        <div className="admin-state">
          <h3>No users match your search</h3>
          <p>Try a different name or email.</p>
        </div>
      ) : (
        <div className="admin-user-list">
          {visibleUsers.map((user, index) => (
            <article className="admin-user admin-active-user" key={user.userId}>
              <div className="admin-user-identity">
                <h3 ref={index === 0 ? firstUserHeading : undefined} tabIndex={-1}>
                  {user.displayName}
                </h3>
                <a href={`mailto:${user.email}`}>{user.email}</a>
                <p>Registered {registrationDate.format(new Date(user.createdAt))}</p>
              </div>
              {user.status === 'SUSPENDED' ? (
                <p className="admin-track-state">Account suspended</p>
              ) : user.administrator ? (
                <p className="admin-track-state">Administrator · All active tracks available</p>
              ) : (
                <TrackGrantControls user={user} />
              )}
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
  }, [mutation.error, mutation.isError, optionsQuery.data, optionsQuery.isSuccess]);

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
              document.querySelector<HTMLElement>('#users-heading')?.focus();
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
        <button
          type="button"
          onClick={() => {
            focusAfterTrackRefresh.current = true;
            void optionsQuery.refetch();
          }}
        >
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
            ? `The account for ${user.displayName} (${user.email}) changed. Registered users were refreshed.`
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
