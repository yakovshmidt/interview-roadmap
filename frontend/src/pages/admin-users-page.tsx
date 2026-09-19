import { useEffect, useMemo, useRef, useState } from 'react';

import { SiteHeader } from '../components/site-header';
import { AdminRoadmapCanvasEditor } from '../features/admin/roadmap/admin-roadmap-canvas-editor';
import type { AdminRoadmapProblemCode } from '../features/admin/roadmap/admin-roadmap';
import {
  AdminUsersApiError,
  type AdminUser,
  type TrackGrantInput,
  useTrackGrantMutation,
  useTrackGrantOptions,
  useUsers,
} from '../features/admin/users/admin-users';
import { useAuthSession } from '../features/auth/auth-session';
import { useDocumentTitle } from '../features/navigation/use-document-title';

const registrationDate = new Intl.DateTimeFormat('en-GB', {
  dateStyle: 'medium',
  timeStyle: 'short',
});

function isAccessDenied(error: Error): boolean {
  return error instanceof AdminUsersApiError && (error.status === 401 || error.status === 403);
}

export function AdminUsersPage() {
  useDocumentTitle('Roadmap administration | Blueprint');
  const sessionQuery = useAuthSession();
  const session = sessionQuery.data;
  const administratorId =
    session?.authenticated === true && session.status === 'ACTIVE' && session.administrator
      ? session.userId
      : null;

  return (
    <>
      <SiteHeader />
      <main className="admin-page">
        <header className="admin-page-heading">
          <p className="article-kicker">Administration</p>
          <h1 tabIndex={-1}>Roadmap administration</h1>
          <p>Manage learner access and personal preparation paths.</p>
        </header>
        {administratorId ? (
          <UsersSection administratorId={administratorId} />
        ) : sessionQuery.isPending ? (
          <div className="admin-state" aria-busy="true">
            Checking administrator access…
          </div>
        ) : sessionQuery.isError ? (
          <div className="admin-state" role="alert">
            <h2>Could not check administrator access</h2>
            <p>Your account state could not be loaded.</p>
            <button type="button" onClick={() => void sessionQuery.refetch()}>
              Try again
            </button>
          </div>
        ) : (
          <div className="admin-state" role="alert">
            <h2>Administrator access required</h2>
            <p>Sign in with an active administrator account.</p>
          </div>
        )}
      </main>
    </>
  );
}

function UsersSection({ administratorId }: { readonly administratorId: string }) {
  const [search, setSearch] = useState('');
  const [accountType, setAccountType] = useState<'users' | 'administrators'>('users');
  const [status, setStatus] = useState<'' | 'ACTIVE' | 'SUSPENDED'>('');
  const [sort, setSort] = useState<'createdAt' | 'name' | 'email'>('createdAt');
  const [direction, setDirection] = useState<'ASC' | 'DESC'>('DESC');
  const [page, setPage] = useState(0);
  const deferredSearch = useDebouncedValue(search, 300);
  const usersQuery = useUsers({
    search: deferredSearch.trim(),
    administrator: accountType === 'administrators',
    status,
    page,
    size: 20,
    sort,
    direction,
  });
  const [requestedOpenRoadmapUserId, setRequestedOpenRoadmapUserId] = useState<string | null>(null);
  const focusAfterRetry = useRef(false);
  const firstUserHeading = useRef<HTMLHeadingElement>(null);
  const emptyUsersHeading = useRef<HTMLHeadingElement>(null);
  const accessDenied = usersQuery.isError && isAccessDenied(usersQuery.error);
  const openRoadmapUserId =
    requestedOpenRoadmapUserId !== null &&
    usersQuery.data?.users.some(
      (user) =>
        user.userId === requestedOpenRoadmapUserId &&
        user.status === 'ACTIVE' &&
        (accountType === 'administrators' ? user.administrator : !user.administrator),
    ) === true
      ? requestedOpenRoadmapUserId
      : null;
  const normalizedSearch = search.trim().toLocaleLowerCase();
  const visibleUsers =
    usersQuery.data?.users.filter(
      (user) =>
        (accountType === 'administrators' ? user.administrator : !user.administrator) &&
        (status === '' || user.status === status) &&
        (normalizedSearch === '' ||
          user.displayName.toLocaleLowerCase().includes(normalizedSearch) ||
          user.email.toLocaleLowerCase().includes(normalizedSearch)),
    ) ?? [];

  useEffect(() => {
    if (focusAfterRetry.current && usersQuery.isSuccess) {
      (firstUserHeading.current ?? emptyUsersHeading.current)?.focus();
      focusAfterRetry.current = false;
    }
  }, [usersQuery.data, usersQuery.isSuccess]);
  useEffect(() => {
    if (
      requestedOpenRoadmapUserId === null ||
      !usersQuery.isSuccess ||
      usersQuery.data.users.some(
        (user) =>
          user.userId === requestedOpenRoadmapUserId &&
          user.status === 'ACTIVE' &&
          (accountType === 'administrators' ? user.administrator : !user.administrator),
      )
    ) {
      return;
    }
    let active = true;
    window.queueMicrotask(() => {
      if (active) setRequestedOpenRoadmapUserId(null);
    });
    return () => {
      active = false;
    };
  }, [accountType, requestedOpenRoadmapUserId, usersQuery.data, usersQuery.isSuccess]);

  return (
    <section className="admin-users-section" aria-labelledby="users-heading">
      <header>
        <h2 id="users-heading" tabIndex={-1}>
          Accounts
        </h2>
      </header>

      {usersQuery.isSuccess ? (
        <>
          <fieldset className="admin-account-tabs">
            <legend className="visually-hidden">Account type</legend>
            <button
              type="button"
              aria-pressed={accountType === 'users'}
              disabled={openRoadmapUserId !== null}
              onClick={() => {
                setAccountType('users');
                setSearch('');
                setPage(0);
              }}
            >
              Users
            </button>
            <button
              type="button"
              aria-pressed={accountType === 'administrators'}
              disabled={openRoadmapUserId !== null}
              onClick={() => {
                setAccountType('administrators');
                setSearch('');
                setPage(0);
              }}
            >
              Administrators
            </button>
          </fieldset>
          <label className="admin-user-search" htmlFor="admin-user-search">
            <span>Search {accountType}</span>
            <input
              id="admin-user-search"
              aria-label={`Search ${accountType}`}
              type="search"
              maxLength={200}
              disabled={openRoadmapUserId !== null}
              value={search}
              placeholder="Name or email"
              onChange={(event) => {
                setSearch(event.target.value);
                setPage(0);
              }}
            />
          </label>
          <div className="admin-user-filters">
            <label>
              <span>Status</span>
              <select
                aria-label="Filter by account status"
                disabled={openRoadmapUserId !== null}
                value={status}
                onChange={(event) => {
                  setStatus(event.target.value as '' | 'ACTIVE' | 'SUSPENDED');
                  setPage(0);
                }}
              >
                <option value="">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="SUSPENDED">Suspended</option>
              </select>
            </label>
            <label>
              <span>Sort by</span>
              <select
                aria-label="Sort accounts"
                disabled={openRoadmapUserId !== null}
                value={`${sort}:${direction}`}
                onChange={(event) => {
                  const [nextSort, nextDirection] = event.target.value.split(':') as [
                    'createdAt' | 'name' | 'email',
                    'ASC' | 'DESC',
                  ];
                  setSort(nextSort);
                  setDirection(nextDirection);
                  setPage(0);
                }}
              >
                <option value="createdAt:DESC">Newest first</option>
                <option value="createdAt:ASC">Oldest first</option>
                <option value="name:ASC">Name A–Z</option>
                <option value="name:DESC">Name Z–A</option>
                <option value="email:ASC">Email A–Z</option>
                <option value="email:DESC">Email Z–A</option>
              </select>
            </label>
          </div>
          <p className="admin-search-status" role="status" aria-live="polite">
            {visibleUsers.length} of {usersQuery.data.totalElements}{' '}
            {accountType === 'administrators'
              ? usersQuery.data.totalElements === 1
                ? 'administrator'
                : 'administrators'
              : usersQuery.data.totalElements === 1
                ? 'user'
                : 'users'}{' '}
            shown
          </p>
        </>
      ) : null}

      {usersQuery.isPending ? (
        <div className="admin-state" aria-busy="true">
          Loading registered users…
        </div>
      ) : usersQuery.isError ? (
        <div className="admin-state" role="alert">
          <h3>{accessDenied ? 'Administrator access required' : 'Could not load users'}</h3>
          {accessDenied ? <p>Sign in with an active administrator account.</p> : null}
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
      ) : visibleUsers.length === 0 && search === '' && status === '' ? (
        <div className="admin-state">
          <h3 ref={emptyUsersHeading} tabIndex={-1}>
            No {accountType} yet
          </h3>
          <p>
            {accountType === 'administrators'
              ? 'Administrator accounts appear here.'
              : 'Users appear here after registration.'}
          </p>
        </div>
      ) : visibleUsers.length === 0 ? (
        <div className="admin-state">
          <h3 ref={emptyUsersHeading} tabIndex={-1}>
            No {accountType} match your search
          </h3>
          <p>Try a different name or email.</p>
        </div>
      ) : (
        <>
          <div className="admin-user-list">
            {visibleUsers.map((user, index) => (
              <article className="admin-user admin-active-user" key={user.userId}>
                <div className="admin-user-identity">
                  <h3 ref={index === 0 ? firstUserHeading : undefined} tabIndex={-1}>
                    {user.displayName}
                  </h3>
                  <a href={`mailto:${user.email}`}>{user.email}</a>
                  {!user.emailVerified ? (
                    <span className="email-status">Unverified email</span>
                  ) : null}
                  <p>Registered {registrationDate.format(new Date(user.createdAt))}</p>
                </div>
                {user.status === 'SUSPENDED' ? (
                  <p className="admin-track-state">Account suspended</p>
                ) : user.administrator && user.userId !== administratorId ? (
                  <p className="admin-track-state">Managed by this administrator</p>
                ) : (
                  <TrackGrantControls
                    user={user}
                    roadmapOpen={openRoadmapUserId === user.userId}
                    anotherRoadmapOpen={
                      openRoadmapUserId !== null && openRoadmapUserId !== user.userId
                    }
                    onRoadmapOpenChange={(open) => {
                      setRequestedOpenRoadmapUserId(open ? user.userId : null);
                    }}
                  />
                )}
              </article>
            ))}
          </div>
          {usersQuery.data.totalPages > 1 ? (
            <nav className="admin-user-pagination" aria-label="Account pages">
              <button
                type="button"
                disabled={page === 0 || openRoadmapUserId !== null}
                onClick={() => {
                  setPage((current) => Math.max(0, current - 1));
                }}
              >
                Previous
              </button>
              <span>
                Page {usersQuery.data.page + 1} of {usersQuery.data.totalPages}
              </span>
              <button
                type="button"
                disabled={page + 1 >= usersQuery.data.totalPages || openRoadmapUserId !== null}
                onClick={() => {
                  setPage((current) => current + 1);
                }}
              >
                Next
              </button>
            </nav>
          ) : null}
        </>
      )}
    </section>
  );
}

function useDebouncedValue<T>(value: T, delay: number): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebounced(value);
    }, delay);
    return () => {
      window.clearTimeout(timer);
    };
  }, [delay, value]);
  return debounced;
}

function TrackGrantControls({
  user,
  roadmapOpen,
  anotherRoadmapOpen,
  onRoadmapOpenChange,
}: {
  readonly user: AdminUser;
  readonly roadmapOpen: boolean;
  readonly anotherRoadmapOpen: boolean;
  readonly onRoadmapOpenChange: (open: boolean) => void;
}) {
  const optionsQuery = useTrackGrantOptions(user.userId);
  const mutation = useTrackGrantMutation(user.userId);
  const [announcement, setAnnouncement] = useState('');
  const [roadmapDirty, setRoadmapDirty] = useState(false);
  const [roadmapSaving, setRoadmapSaving] = useState(false);
  const focusAfterTrackRefresh = useRef(false);
  const emptyState = useRef<HTMLParagraphElement>(null);
  const trackAccess = useRef<HTMLDivElement>(null);
  const grantedTracks = useMemo(
    () => optionsQuery.data?.filter(({ granted }) => granted) ?? [],
    [optionsQuery.data],
  );
  const roadmapEditorId = `roadmap-editor-${user.userId}`;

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
      !window.confirm(
        user.administrator
          ? `Remove ${input.title} from ${user.displayName}'s personal roadmap?`
          : `Revoke ${input.title} from ${user.displayName} (${user.email})?`,
      )
    ) {
      return;
    }
    setAnnouncement('');
    mutation.mutate(input, {
      onSuccess: () => {
        setAnnouncement(
          user.administrator
            ? `${input.title} was ${input.granted ? 'added to' : 'removed from'} ${user.displayName}'s personal roadmap.`
            : `${input.title} was ${input.granted ? 'granted to' : 'revoked from'} ${user.displayName} (${user.email}).`,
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

  const recoverRoadmapFocus = (code: AdminRoadmapProblemCode | null) => {
    if (code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' || code === 'TRACK_NOT_FOUND') {
      focusAfterTrackRefresh.current = true;
      onRoadmapOpenChange(false);
    } else if (code === 'USER_NOT_ACTIVE' || code === 'USER_NOT_FOUND') {
      window.requestAnimationFrame(() => {
        document.querySelector<HTMLElement>('#users-heading')?.focus();
      });
    }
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
    <div className="admin-track-access" ref={trackAccess}>
      <div aria-label={`Track access for ${user.displayName}, ${user.email}`}>
        <header className="admin-track-access-heading">
          <h4>{user.administrator ? 'Personal roadmap tracks' : 'Track access'}</h4>
          <p>
            {user.administrator
              ? 'Choose which tracks appear in this administrator’s roadmap. Administrator access to materials is unchanged.'
              : 'Choose which tracks this learner can open.'}
          </p>
        </header>
        <span className="visually-hidden" aria-live="polite">
          {announcement}
        </span>
        <div className="admin-track-table-scroll">
          <table className="admin-track-table">
            <caption className="visually-hidden">
              {user.administrator
                ? `Personal roadmap tracks for ${user.displayName}`
                : `Track access for ${user.displayName}`}
            </caption>
            <thead>
              <tr>
                <th scope="col">Track</th>
                <th scope="col">Status</th>
                <th scope="col">Action</th>
              </tr>
            </thead>
            <tbody>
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
                  <tr key={option.trackKey}>
                    <th scope="row">{option.title}</th>
                    <td>
                      {user.administrator
                        ? option.granted
                          ? 'Included'
                          : 'Excluded'
                        : option.granted
                          ? 'Granted'
                          : 'Not granted'}
                    </td>
                    <td>
                      <button
                        className={`admin-action ${option.granted ? 'admin-action-secondary' : 'admin-action-primary'}`}
                        type="button"
                        disabled={mutation.isPending || roadmapSaving || roadmapOpen}
                        aria-label={
                          user.administrator
                            ? `${option.granted ? 'Remove' : 'Add'} ${option.title} ${option.granted ? 'from' : 'to'} ${user.displayName}'s personal roadmap`
                            : `${option.granted ? 'Revoke' : 'Grant'} ${option.title} ${option.granted ? 'from' : 'to'} ${user.displayName}, ${user.email}`
                        }
                        onClick={() => {
                          changeGrant(input);
                        }}
                      >
                        {isCurrentMutation
                          ? input.granted
                            ? 'Granting…'
                            : 'Revoking…'
                          : input.granted
                            ? user.administrator
                              ? 'Add'
                              : 'Grant'
                            : user.administrator
                              ? 'Remove'
                              : 'Revoke'}
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
        {grantedTracks.length > 0 || roadmapOpen ? (
          <button
            className="admin-roadmap-toggle"
            type="button"
            aria-controls={roadmapEditorId}
            aria-expanded={roadmapOpen}
            aria-label={`${roadmapOpen ? 'Close roadmap editor for' : 'Configure roadmap for'} ${user.displayName}, ${user.email}`}
            disabled={roadmapSaving || anotherRoadmapOpen}
            title={anotherRoadmapOpen ? 'Close the open roadmap editor first.' : undefined}
            onClick={() => {
              if (
                roadmapOpen &&
                roadmapDirty &&
                !window.confirm('Close the roadmap editor and discard unsaved changes?')
              ) {
                return;
              }
              onRoadmapOpenChange(!roadmapOpen);
              if (roadmapOpen) setRoadmapDirty(false);
            }}
          >
            {roadmapOpen ? 'Close roadmap editor' : 'Configure roadmap'}
          </button>
        ) : grantedTracks.length === 0 ? (
          <p className="admin-roadmap-hint">
            {user.administrator
              ? 'Add a track to start building this roadmap.'
              : 'Grant a track to start building this roadmap.'}
          </p>
        ) : null}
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
      {roadmapOpen && grantedTracks.length > 0 ? (
        <AdminRoadmapCanvasEditor
          user={user}
          grantedTracks={grantedTracks}
          editorId={roadmapEditorId}
          onDirtyChange={setRoadmapDirty}
          onPendingChange={setRoadmapSaving}
          onRecoveryFocus={recoverRoadmapFocus}
        />
      ) : null}
    </div>
  );
}
