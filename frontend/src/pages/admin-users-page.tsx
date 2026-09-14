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
  useDocumentTitle('User administration | Blueprint');
  const sessionQuery = useAuthSession();
  const administrator =
    sessionQuery.data?.authenticated === true &&
    sessionQuery.data.status === 'ACTIVE' &&
    sessionQuery.data.administrator;

  return (
    <>
      <SiteHeader />
      <main className="admin-page">
        <header className="admin-page-heading">
          <p className="article-kicker">Administration</p>
          <h1 tabIndex={-1}>User access</h1>
          <p>Manage track access and each learner's preparation order.</p>
        </header>
        {administrator ? (
          <UsersSection />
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
        <h2 id="users-heading" tabIndex={-1}>
          Registered users
        </h2>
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
      ) : usersQuery.data.length === 0 ? (
        <div className="admin-state">
          <h3 ref={emptyUsersHeading} tabIndex={-1}>
            No users yet
          </h3>
          <p>Users appear here after their first sign-in.</p>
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
                {!user.emailVerified ? (
                  <span className="email-status">Unverified email</span>
                ) : null}
                <p>Registered {registrationDate.format(new Date(user.createdAt))}</p>
              </div>
              {user.status === 'SUSPENDED' ? (
                <p className="admin-track-state">Account suspended</p>
              ) : user.administrator ? (
                <p className="admin-track-state">Administrator · All active tracks</p>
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
  const [roadmapOpen, setRoadmapOpen] = useState(false);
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

  const recoverRoadmapFocus = (code: AdminRoadmapProblemCode | null) => {
    if (code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' || code === 'TRACK_NOT_FOUND') {
      focusAfterTrackRefresh.current = true;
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
          <h4>Track access</h4>
          <p>Choose which tracks this learner can open.</p>
        </header>
        <span className="visually-hidden" aria-live="polite">
          {announcement}
        </span>
        <div className="admin-track-options">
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
                  disabled={mutation.isPending || roadmapSaving}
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
        </div>
        {grantedTracks.length > 0 ? (
          <button
            className="admin-roadmap-toggle"
            type="button"
            aria-controls={roadmapEditorId}
            aria-expanded={roadmapOpen}
            aria-label={`${roadmapOpen ? 'Close roadmap editor for' : 'Configure roadmap for'} ${user.displayName}, ${user.email}`}
            disabled={roadmapSaving}
            onClick={() => {
              if (
                roadmapOpen &&
                roadmapDirty &&
                !window.confirm('Close the roadmap editor and discard unsaved changes?')
              ) {
                return;
              }
              setRoadmapOpen(!roadmapOpen);
              if (roadmapOpen) setRoadmapDirty(false);
            }}
          >
            {roadmapOpen ? 'Close roadmap editor' : 'Configure roadmap'}
          </button>
        ) : grantedTracks.length === 0 ? (
          <p className="admin-roadmap-hint">Grant a track to start building this roadmap.</p>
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
