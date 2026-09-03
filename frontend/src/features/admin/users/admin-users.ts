import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { type AccountStatus, fetchCsrfToken } from '../../auth/auth-session';

export type AdminUser = {
  readonly userId: string;
  readonly email: string;
  readonly displayName: string;
  readonly status: AccountStatus;
  readonly createdAt: string;
};

export type UserDecision = 'approve' | 'reject';

type UsersResponse = {
  readonly users: readonly AdminUser[];
};

type UserDecisionInput = {
  readonly userId: string;
  readonly decision: UserDecision;
};

export class AdminUsersApiError extends Error {
  constructor(readonly status: number) {
    super(`Admin users request failed with ${String(status)}`);
  }
}

const pendingUsersQueryKey = ['admin', 'users', 'PENDING'] as const;
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

function isAccountStatus(value: unknown): value is AccountStatus {
  return value === 'PENDING' || value === 'ACTIVE' || value === 'REJECTED' || value === 'SUSPENDED';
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
    typeof user.displayName === 'string' &&
    isAccountStatus(user.status) &&
    typeof user.createdAt === 'string' &&
    !Number.isNaN(Date.parse(user.createdAt))
  );
}

function isUsersResponse(value: unknown): value is UsersResponse {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const users = (value as Record<string, unknown>).users;
  return Array.isArray(users) && users.every(isAdminUser);
}

async function fetchPendingUsers(): Promise<readonly AdminUser[]> {
  const response = await fetch('/api/v1/admin/users?status=PENDING', {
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

async function decideUser({ userId, decision }: UserDecisionInput): Promise<void> {
  const csrfToken = await fetchCsrfToken();
  const response = await fetch(`/api/v1/admin/users/${userId}/${decision}`, {
    method: 'POST',
    credentials: 'same-origin',
    headers: { [csrfToken.headerName]: csrfToken.token },
  });
  if (!response.ok) {
    throw new AdminUsersApiError(response.status);
  }
}

export function usePendingUsers() {
  return useQuery({
    queryKey: pendingUsersQueryKey,
    queryFn: fetchPendingUsers,
  });
}

export function useUserDecision() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: decideUser,
    onError: async (error) => {
      if (error instanceof AdminUsersApiError && error.status === 409) {
        await queryClient.invalidateQueries({ queryKey: pendingUsersQueryKey });
      }
    },
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: pendingUsersQueryKey });
    },
  });
}
