import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import {
  AuthApiError,
  type AccountStatus,
  fetchCsrfToken,
  retirePrivilegedSession,
} from '../../auth/auth-session';

export type AdminUser = {
  readonly userId: string;
  readonly email: string;
  readonly emailVerified: boolean;
  readonly displayName: string;
  readonly status: AccountStatus;
  readonly createdAt: string;
  readonly administrator: boolean;
};

export type TrackGrantOption = {
  readonly trackKey: string;
  readonly title: string;
  readonly granted: boolean;
};

type UsersResponse = {
  readonly users: readonly AdminUser[];
};

export type TrackGrantInput = {
  readonly userId: string;
  readonly trackKey: string;
  readonly title: string;
  readonly granted: boolean;
};

export class AdminUsersApiError extends Error {
  constructor(readonly status: number) {
    super(`Admin users request failed with ${String(status)}`);
  }
}

export const usersQueryKey = ['admin', 'users'] as const;
export const trackGrantsQueryKey = (userId: string) =>
  ['admin', 'users', userId, 'track-grants'] as const;
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

function isAccountStatus(value: unknown): value is AccountStatus {
  return value === 'ACTIVE' || value === 'SUSPENDED';
}

function isAdminUser(value: unknown): value is AdminUser {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const user = value as Record<string, unknown>;
  return (
    typeof user.userId === 'string' &&
    uuidPattern.test(user.userId) &&
    typeof user.email === 'string' &&
    typeof user.emailVerified === 'boolean' &&
    typeof user.displayName === 'string' &&
    isAccountStatus(user.status) &&
    typeof user.createdAt === 'string' &&
    !Number.isNaN(Date.parse(user.createdAt)) &&
    typeof user.administrator === 'boolean'
  );
}

function isUsersResponse(value: unknown): value is UsersResponse {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const users = (value as Record<string, unknown>).users;
  return Array.isArray(users) && users.every(isAdminUser);
}

function isTrackGrantOption(value: unknown): value is TrackGrantOption {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const option = value as Record<string, unknown>;
  return (
    typeof option.trackKey === 'string' &&
    typeof option.title === 'string' &&
    typeof option.granted === 'boolean'
  );
}

function isTrackGrantOptionsResponse(
  value: unknown,
): value is { readonly tracks: readonly TrackGrantOption[] } {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const tracks = (value as Record<string, unknown>).tracks;
  return Array.isArray(tracks) && tracks.every(isTrackGrantOption);
}

async function fetchUsers(): Promise<readonly AdminUser[]> {
  const response = await fetch('/api/v1/admin/users', {
    credentials: 'same-origin',
  });
  if (!response.ok) {
    throw new AdminUsersApiError(response.status);
  }

  const body: unknown = await response.json();
  if (!isUsersResponse(body)) {
    throw new Error('Admin users response does not match the API contract');
  }
  return body.users;
}

async function fetchTrackGrantOptions(userId: string): Promise<readonly TrackGrantOption[]> {
  const response = await fetch(`/api/v1/admin/users/${userId}/track-grants`, {
    credentials: 'same-origin',
  });
  if (!response.ok) {
    throw new AdminUsersApiError(response.status);
  }
  const body: unknown = await response.json();
  if (!isTrackGrantOptionsResponse(body)) {
    throw new Error('Track grants response does not match the API contract');
  }
  return body.tracks;
}

export function useUsers() {
  const queryClient = useQueryClient();
  return useQuery({
    queryKey: usersQueryKey,
    queryFn: async () => {
      try {
        return await fetchUsers();
      } catch (error) {
        handleAdminAuthorizationError(queryClient, error);
        throw error;
      }
    },
  });
}

export function useTrackGrantOptions(userId: string) {
  const queryClient = useQueryClient();
  return useQuery({
    queryKey: trackGrantsQueryKey(userId),
    queryFn: async () => {
      try {
        return await fetchTrackGrantOptions(userId);
      } catch (error) {
        handleAdminAuthorizationError(queryClient, error);
        throw error;
      }
    },
  });
}

async function changeTrackGrant(input: TrackGrantInput): Promise<void> {
  const csrfToken = await fetchCsrfToken();
  const url = `/api/v1/admin/users/${input.userId}/track-grants`;
  const response = await fetch(input.granted ? url : `${url}/${input.trackKey}`, {
    method: input.granted ? 'POST' : 'DELETE',
    credentials: 'same-origin',
    headers: {
      [csrfToken.headerName]: csrfToken.token,
      ...(input.granted ? { 'Content-Type': 'application/json' } : {}),
    },
    ...(input.granted ? { body: JSON.stringify({ trackKey: input.trackKey }) } : {}),
  });
  if (!response.ok) {
    throw new AdminUsersApiError(response.status);
  }
}

export function useTrackGrantMutation(userId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: changeTrackGrant,
    onError: async (error) => {
      handleAdminAuthorizationError(queryClient, error);
      if (!(error instanceof AdminUsersApiError)) {
        return;
      }
      if (error.status === 409) {
        await queryClient.invalidateQueries({ queryKey: usersQueryKey });
      } else if (error.status === 404) {
        await queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) });
      }
    },
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) }),
        queryClient.invalidateQueries({ queryKey: ['admin', 'users', userId, 'roadmap'] }),
        queryClient.invalidateQueries({ queryKey: ['tracks', 'mine', userId] }),
        queryClient.invalidateQueries({ queryKey: ['roadmap-graph', userId] }),
        queryClient.invalidateQueries({ queryKey: ['progress-summary', userId] }),
      ]);
    },
  });
}

function handleAdminAuthorizationError(
  queryClient: ReturnType<typeof useQueryClient>,
  error: unknown,
) {
  if (
    (error instanceof AdminUsersApiError || error instanceof AuthApiError) &&
    (error.status === 401 || error.status === 403)
  ) {
    retirePrivilegedSession(queryClient);
  }
}
