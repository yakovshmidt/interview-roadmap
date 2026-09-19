import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { AuthApiError, fetchCsrfToken, retirePrivilegedSession } from '../../auth/auth-session';
import type { RoadmapEdge, RoadmapNodePosition } from '../../roadmap/roadmap-graph';
import {
  adminRoadmapQueryKey,
  parseAdminRoadmap,
  type AdminRoadmapProblemCode,
  type AdminRoadmapState,
} from './admin-roadmap';
import { trackGrantsQueryKey, usersQueryKey } from '../users/admin-users';

export type RoadmapTemplateSummary = {
  readonly id: string;
  readonly name: string;
  readonly description: string;
  readonly version: number;
  readonly trackCount: number;
};

export type RoadmapTemplateProblemCode =
  | AdminRoadmapProblemCode
  | 'ROADMAP_TEMPLATE_CONCURRENT_UPDATE'
  | 'ROADMAP_TEMPLATE_INVALID'
  | 'ROADMAP_TEMPLATE_NOT_FOUND';

const roadmapTemplateProblemCodes = new Set<RoadmapTemplateProblemCode>([
  'ADMINISTRATOR_ACCESS_REQUIRED',
  'INVALID_ROADMAP',
  'ROADMAP_CONCURRENT_UPDATE',
  'ROADMAP_CYCLE',
  'ROADMAP_ENDPOINTS_REQUIRED',
  'ROADMAP_TRACK_NOT_ACCESSIBLE',
  'TRACK_NOT_FOUND',
  'USER_NOT_ACTIVE',
  'USER_NOT_FOUND',
  'ROADMAP_TEMPLATE_CONCURRENT_UPDATE',
  'ROADMAP_TEMPLATE_INVALID',
  'ROADMAP_TEMPLATE_NOT_FOUND',
]);

export class RoadmapTemplateApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: RoadmapTemplateProblemCode | null,
  ) {
    super(`Roadmap template request failed with ${String(status)}`);
  }
}

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
export const roadmapTemplatesQueryKey = ['admin', 'roadmap-templates'] as const;

export type SaveRoadmapTemplateInput = {
  readonly templateId?: string;
  readonly expectedVersion?: number;
  readonly name: string;
  readonly description: string;
  readonly trackKeys: readonly string[];
  readonly edges: readonly RoadmapEdge[];
  readonly nodes: readonly RoadmapNodePosition[];
  readonly startTrackKeys: readonly string[];
  readonly endTrackKeys: readonly string[];
};

function isTemplate(value: unknown): value is RoadmapTemplateSummary {
  if (typeof value !== 'object' || value === null) return false;
  const template = value as Record<string, unknown>;
  return (
    typeof template.id === 'string' &&
    uuidPattern.test(template.id) &&
    typeof template.name === 'string' &&
    typeof template.description === 'string' &&
    typeof template.version === 'number' &&
    Number.isSafeInteger(template.version) &&
    template.version >= 0 &&
    typeof template.trackCount === 'number' &&
    Number.isSafeInteger(template.trackCount) &&
    template.trackCount > 0
  );
}

async function fetchTemplates(): Promise<readonly RoadmapTemplateSummary[]> {
  const response = await fetch('/api/v1/admin/roadmap-templates', { credentials: 'same-origin' });
  if (!response.ok) throw await createRoadmapTemplateError(response);
  const body: unknown = await response.json();
  if (typeof body !== 'object' || body === null) {
    throw new Error('Roadmap templates response does not match the API contract');
  }
  const templates = (body as Record<string, unknown>).templates;
  if (!Array.isArray(templates) || !templates.every(isTemplate)) {
    throw new Error('Roadmap templates response does not match the API contract');
  }
  return templates;
}

async function applyTemplate(input: {
  readonly userId: string;
  readonly templateId: string;
  readonly expectedTemplateVersion: number;
  readonly expectedRoadmapVersion: number;
}): Promise<AdminRoadmapState> {
  const csrf = await fetchCsrfToken();
  const response = await fetch(`/api/v1/admin/users/${input.userId}/roadmap-template`, {
    method: 'POST',
    credentials: 'same-origin',
    headers: {
      [csrf.headerName]: csrf.token,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      templateId: input.templateId,
      expectedTemplateVersion: input.expectedTemplateVersion,
      expectedRoadmapVersion: input.expectedRoadmapVersion,
    }),
  });
  if (!response.ok) throw await createRoadmapTemplateError(response);
  return parseAdminRoadmap(await response.json());
}

async function saveTemplate(input: SaveRoadmapTemplateInput): Promise<void> {
  const csrf = await fetchCsrfToken();
  const updating = input.templateId !== undefined;
  const response = await fetch(
    updating
      ? `/api/v1/admin/roadmap-templates/${input.templateId}`
      : '/api/v1/admin/roadmap-templates',
    {
      method: updating ? 'PUT' : 'POST',
      credentials: 'same-origin',
      headers: { [csrf.headerName]: csrf.token, 'Content-Type': 'application/json' },
      body: JSON.stringify({
        expectedVersion: input.expectedVersion,
        name: input.name,
        description: input.description,
        trackKeys: input.trackKeys,
        edges: input.edges,
        nodes: input.nodes,
        startTrackKeys: input.startTrackKeys,
        endTrackKeys: input.endTrackKeys,
      }),
    },
  );
  if (!response.ok) throw await createRoadmapTemplateError(response);
}

async function deleteTemplate(input: {
  readonly templateId: string;
  readonly expectedVersion: number;
}): Promise<void> {
  const csrf = await fetchCsrfToken();
  const parameters = new URLSearchParams({ expectedVersion: String(input.expectedVersion) });
  const response = await fetch(
    `/api/v1/admin/roadmap-templates/${input.templateId}?${parameters.toString()}`,
    { method: 'DELETE', credentials: 'same-origin', headers: { [csrf.headerName]: csrf.token } },
  );
  if (!response.ok) throw await createRoadmapTemplateError(response);
}

export function useRoadmapTemplates() {
  const queryClient = useQueryClient();
  return useQuery({
    queryKey: roadmapTemplatesQueryKey,
    queryFn: async () => {
      try {
        return await fetchTemplates();
      } catch (error) {
        handleAuthorizationError(queryClient, error);
        throw error;
      }
    },
    staleTime: 60_000,
  });
}

export function useApplyRoadmapTemplate(userId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: applyTemplate,
    onError: (error) => {
      handleRoadmapTemplateError(queryClient, userId, error);
    },
    onSuccess: async (roadmap) => {
      queryClient.setQueryData(adminRoadmapQueryKey(userId), roadmap);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) }),
        queryClient.invalidateQueries({ queryKey: ['tracks', 'mine', userId] }),
        queryClient.invalidateQueries({ queryKey: ['roadmap-graph', userId] }),
        queryClient.invalidateQueries({ queryKey: ['progress-summary', userId] }),
      ]);
    },
  });
}

export function useSaveRoadmapTemplate() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: saveTemplate,
    onError: (error) => {
      handleAuthorizationError(queryClient, error);
      if (error instanceof RoadmapTemplateApiError) {
        void queryClient.invalidateQueries({ queryKey: roadmapTemplatesQueryKey });
      }
    },
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: roadmapTemplatesQueryKey });
    },
  });
}

export function useDeleteRoadmapTemplate() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deleteTemplate,
    onError: (error) => {
      handleAuthorizationError(queryClient, error);
      if (error instanceof RoadmapTemplateApiError) {
        void queryClient.invalidateQueries({ queryKey: roadmapTemplatesQueryKey });
      }
    },
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: roadmapTemplatesQueryKey });
    },
  });
}

function handleAuthorizationError(queryClient: ReturnType<typeof useQueryClient>, error: unknown) {
  if (
    (error instanceof RoadmapTemplateApiError || error instanceof AuthApiError) &&
    (error.status === 401 || error.status === 403)
  ) {
    retirePrivilegedSession(queryClient);
  }
}

async function createRoadmapTemplateError(response: Response) {
  let code: RoadmapTemplateProblemCode | null = null;
  try {
    const body: unknown = await response.json();
    const candidate =
      typeof body === 'object' && body !== null ? (body as { code?: unknown }).code : null;
    if (
      typeof candidate === 'string' &&
      roadmapTemplateProblemCodes.has(candidate as RoadmapTemplateProblemCode)
    ) {
      code = candidate as RoadmapTemplateProblemCode;
    }
  } catch {
    // Infrastructure failures do not always return a problem document.
  }
  return new RoadmapTemplateApiError(response.status, code);
}

function handleRoadmapTemplateError(
  queryClient: ReturnType<typeof useQueryClient>,
  userId: string,
  error: unknown,
) {
  handleAuthorizationError(queryClient, error);
  if (!(error instanceof RoadmapTemplateApiError)) return;
  if (
    error.code === 'ROADMAP_TEMPLATE_NOT_FOUND' ||
    error.code === 'ROADMAP_TEMPLATE_CONCURRENT_UPDATE'
  ) {
    void queryClient.invalidateQueries({ queryKey: roadmapTemplatesQueryKey });
  }
  if (error.code === 'ROADMAP_TRACK_NOT_ACCESSIBLE' || error.code === 'TRACK_NOT_FOUND') {
    void queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) });
    void queryClient.invalidateQueries({ queryKey: adminRoadmapQueryKey(userId) });
  }
  if (error.code === 'USER_NOT_ACTIVE' || error.code === 'USER_NOT_FOUND') {
    void queryClient.invalidateQueries({ queryKey: usersQueryKey });
    void queryClient.invalidateQueries({ queryKey: trackGrantsQueryKey(userId) });
    void queryClient.invalidateQueries({ queryKey: adminRoadmapQueryKey(userId) });
  }
}
