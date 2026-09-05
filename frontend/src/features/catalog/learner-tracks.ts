import { useQuery } from '@tanstack/react-query';

import { parseTracksResponse, type TrackSummary } from './public-tracks';

export class LearnerTracksApiError extends Error {
  constructor(readonly status: number) {
    super(`Learner tracks request failed with ${String(status)}`);
  }
}

async function fetchLearnerTracks(): Promise<readonly TrackSummary[]> {
  const response = await fetch('/api/v1/learn/tracks', { credentials: 'same-origin' });
  if (!response.ok) {
    throw new LearnerTracksApiError(response.status);
  }
  return parseTracksResponse(await response.json());
}

export function useLearnerTracks(userId: string | null, enabled = true) {
  return useQuery({
    queryKey: ['tracks', 'mine', userId],
    queryFn: fetchLearnerTracks,
    enabled: enabled && userId !== null,
  });
}
