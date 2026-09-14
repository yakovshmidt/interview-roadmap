import { useQuery } from '@tanstack/react-query';
import { parseRoadmapGraph, type RoadmapEdge } from './roadmap-graph';

export type { RoadmapEdge } from './roadmap-graph';

export class RoadmapGraphApiError extends Error {
  constructor(readonly status: number) {
    super(`Roadmap graph request failed with ${String(status)}`);
  }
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
