import { useQuery } from '@tanstack/react-query';
import {
  parseRoadmapGraph,
  parseRoadmapTerminalConnections,
  type RoadmapEdge,
  type RoadmapTerminalConnections,
} from './roadmap-graph';

export type { RoadmapEdge } from './roadmap-graph';

export class RoadmapGraphApiError extends Error {
  constructor(readonly status: number) {
    super(`Roadmap graph request failed with ${String(status)}`);
  }
}

export type RoadmapGraphState = RoadmapTerminalConnections & {
  readonly edges: readonly RoadmapEdge[];
};

async function fetchRoadmapGraph(): Promise<RoadmapGraphState> {
  const response = await fetch('/api/v1/learn/roadmap', { credentials: 'same-origin' });
  if (!response.ok) {
    throw new RoadmapGraphApiError(response.status);
  }
  const value: unknown = await response.json();
  return { edges: parseRoadmapGraph(value), ...parseRoadmapTerminalConnections(value) };
}

export function useRoadmapGraph(userId: string, enabled: boolean) {
  return useQuery({
    queryKey: ['roadmap-graph', userId],
    queryFn: fetchRoadmapGraph,
    enabled,
    staleTime: 30_000,
  });
}
