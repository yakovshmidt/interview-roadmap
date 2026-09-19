import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { AuthApiError, fetchCsrfToken, retirePrivilegedSession } from '../../auth/auth-session';
import {
  parseRoadmapGraph,
  parseRoadmapNodePositions,
  parseRoadmapTerminalConnections,
  type RoadmapEdge,
  type RoadmapNodePosition,
} from '../../roadmap/roadmap-graph';
import { trackGrantsQueryKey, usersQueryKey } from '../users/admin-users';

export type AdminRoadmapProblemCode =
  | 'ADMINISTRATOR_ACCESS_REQUIRED'
  | 'INVALID_ROADMAP'
  | 'ROADMAP_CONCURRENT_UPDATE'
  | 'ROADMAP_CYCLE'
  | 'ROADMAP_ENDPOINTS_REQUIRED'
  | 'ROADMAP_TRACK_NOT_ACCESSIBLE'
  | 'TRACK_NOT_FOUND'
  | 'USER_NOT_ACTIVE'
  | 'USER_NOT_FOUND';

const adminRoadmapProblemCodes = new Set<AdminRoadmapProblemCode>([
  'ADMINISTRATOR_ACCESS_REQUIRED',
  'INVALID_ROADMAP',
  'ROADMAP_CONCURRENT_UPDATE',
  'ROADMAP_CYCLE',
  'ROADMAP_ENDPOINTS_REQUIRED',
  'ROADMAP_TRACK_NOT_ACCESSIBLE',
  'TRACK_NOT_FOUND',
  'USER_NOT_ACTIVE',
  'USER_NOT_FOUND',
]);

export class AdminRoadmapApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: AdminRoadmapProblemCode | null,
  ) {
    super(`Admin roadmap request failed with ${String(status)}`);
  }
}

export const adminRoadmapQueryKey = (userId: string) =>
  ['admin', 'users', userId, 'roadmap'] as const;

type ReplaceRoadmapRequest = {
  readonly expectedVersion: number;
  readonly edges: readonly RoadmapEdge[];
  readonly nodes: readonly RoadmapNodePosition[];
  readonly startTrackKeys: readonly string[];
  readonly endTrackKeys: readonly string[];
};

export type AdminRoadmapState = {
  readonly version: number;
  readonly edges: readonly RoadmapEdge[];
  readonly nodes: readonly RoadmapNodePosition[];
  readonly startTrackKeys: readonly string[];
  readonly endTrackKeys: readonly string[];
};

export function parseAdminRoadmap(value: unknown): AdminRoadmapState {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Admin roadmap response does not match the API contract');
  }
  const response = value as Record<string, unknown>;
  if (
    typeof response.version !== 'number' ||
    !Number.isSafeInteger(response.version) ||
    response.version < 0
  ) {
    throw new Error('Admin roadmap response does not match the API contract');
  }
  const terminals = parseRoadmapTerminalConnections(value);
  return {
    version: response.version,
    edges: parseRoadmapGraph(value),
    nodes: parseRoadmapNodePositions(value),
    ...terminals,
  };
}

async function fetchAdminRoadmap(userId: string): Promise<AdminRoadmapState> {
  const response = await fetch(`/api/v1/admin/users/${userId}/roadmap`, {
    credentials: 'same-origin',
  });
  if (!response.ok) {
    throw await createAdminRoadmapError(response);
  }
  return parseAdminRoadmap(await response.json());
}

async function replaceAdminRoadmap(
  userId: string,
  roadmap: AdminRoadmapState,
): Promise<AdminRoadmapState> {
  const csrfToken = await fetchCsrfToken();
  const request: ReplaceRoadmapRequest = {
    expectedVersion: roadmap.version,
    edges: [...roadmap.edges],
    nodes: [...roadmap.nodes],
    startTrackKeys: [...roadmap.startTrackKeys],
    endTrackKeys: [...roadmap.endTrackKeys],
  };
  const response = await fetch(`/api/v1/admin/users/${userId}/roadmap`, {
    method: 'PUT',
    credentials: 'same-origin',
    headers: {
      [csrfToken.headerName]: csrfToken.token,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  });
  if (!response.ok) {
    throw await createAdminRoadmapError(response);
  }
  return parseAdminRoadmap(await response.json());
}

export function useAdminRoadmap(userId: string) {
  const queryClient = useQueryClient();
  return useQuery({
    queryKey: adminRoadmapQueryKey(userId),
    queryFn: async () => {
      try {
        return await fetchAdminRoadmap(userId);
      } catch (error) {
        handleAdminRoadmapError(queryClient, userId, error);
        throw error;
      }
    },
  });
}

export function useReplaceAdminRoadmap(userId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (roadmap: AdminRoadmapState) => replaceAdminRoadmap(userId, roadmap),
    onError: (error) => {
      handleAdminRoadmapError(queryClient, userId, error);
    },
    onSuccess: (roadmap) => {
      queryClient.setQueryData(adminRoadmapQueryKey(userId), roadmap);
    },
  });
}

async function createAdminRoadmapError(response: Response) {
  let code: AdminRoadmapProblemCode | null = null;
  try {
    const body: unknown = await response.json();
    const candidate =
      typeof body === 'object' && body !== null ? (body as { code?: unknown }).code : null;
    if (
      typeof candidate === 'string' &&
      adminRoadmapProblemCodes.has(candidate as AdminRoadmapProblemCode)
    ) {
      code = candidate as AdminRoadmapProblemCode;
    }
  } catch {
    // Some infrastructure errors do not return a problem body.
  }
  return new AdminRoadmapApiError(response.status, code);
}

function handleAdminRoadmapError(
  queryClient: ReturnType<typeof useQueryClient>,
  userId: string,
  error: unknown,
) {
  const status =
    error instanceof AdminRoadmapApiError || error instanceof AuthApiError ? error.status : null;
  if (status === 401 || status === 403) {
    retirePrivilegedSession(queryClient);
    return;
  }
  if (!(error instanceof AdminRoadmapApiError)) return;

  if (error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' || error.code === 'TRACK_NOT_FOUND') {
    void queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) });
    void queryClient.invalidateQueries({ queryKey: adminRoadmapQueryKey(userId) });
  } else if (error.code === 'USER_NOT_ACTIVE' || error.code === 'USER_NOT_FOUND') {
    void queryClient.invalidateQueries({ queryKey: usersQueryKey });
    void queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) });
    void queryClient.invalidateQueries({ queryKey: adminRoadmapQueryKey(userId) });
  }
}
