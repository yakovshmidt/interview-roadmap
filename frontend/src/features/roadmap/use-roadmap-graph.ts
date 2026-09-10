import { useQuery } from '@tanstack/react-query';

export type RoadmapEdge = {
  readonly fromTrackKey: string;
  readonly toTrackKey: string;
};

export class RoadmapGraphApiError extends Error {
  constructor(readonly status: number) {
    super(`Roadmap graph request failed with ${String(status)}`);
  }
}

function parseRoadmapGraph(value: unknown): readonly RoadmapEdge[] {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Roadmap graph response does not match the contract');
  }
  const edges = (value as Record<string, unknown>).edges;
  if (!Array.isArray(edges)) {
    throw new Error('Roadmap graph response does not match the contract');
  }

  const parsed = edges.map((value) => {
    if (typeof value !== 'object' || value === null) {
      throw new Error('Roadmap graph response does not match the edge contract');
    }
    const edge = value as Record<string, unknown>;
    if (
      typeof edge.fromTrackKey !== 'string' ||
      edge.fromTrackKey.length === 0 ||
      typeof edge.toTrackKey !== 'string' ||
      edge.toTrackKey.length === 0
    ) {
      throw new Error('Roadmap graph response does not match the edge contract');
    }
    return { fromTrackKey: edge.fromTrackKey, toTrackKey: edge.toTrackKey };
  });

  const identities = new Set(parsed.map((edge) => `${edge.fromTrackKey}\u0000${edge.toTrackKey}`));
  if (identities.size !== parsed.length) {
    throw new Error('Roadmap graph response contains duplicate edges');
  }
  return parsed;
}

async function fetchRoadmapGraph(): Promise<readonly RoadmapEdge[]> {
  const response = await fetch('/api/v1/learn/roadmap', { credentials: 'same-origin' });
  if (!response.ok) {
    throw new RoadmapGraphApiError(response.status);
  }
  return parseRoadmapGraph(await response.json());
}

export function useRoadmapGraph(userId: string, enabled: boolean) {
  return useQuery({
    queryKey: ['roadmap-graph', userId],
    queryFn: fetchRoadmapGraph,
    enabled,
    staleTime: 30_000,
  });
}
