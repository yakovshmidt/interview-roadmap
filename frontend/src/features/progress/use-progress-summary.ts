import { useQuery } from '@tanstack/react-query';

export type TrackProgressSummary = {
  readonly trackKey: string;
  readonly completedTopics: number;
  readonly totalTopics: number;
};

export type LearnerProgressSummary = {
  readonly completedTopics: number;
  readonly totalTopics: number;
  readonly tracks: readonly TrackProgressSummary[];
};

export class ProgressSummaryApiError extends Error {
  constructor(readonly status: number) {
    super(`Progress summary request failed with ${String(status)}`);
  }
}

function isProgressCount(value: unknown): value is number {
  return Number.isInteger(value) && typeof value === 'number' && value >= 0;
}

function parseTrackProgress(value: unknown): TrackProgressSummary {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Progress summary response does not match the track contract');
  }
  const progress = value as Record<string, unknown>;
  if (
    typeof progress.trackKey !== 'string' ||
    progress.trackKey.length === 0 ||
    !isProgressCount(progress.completedTopics) ||
    !isProgressCount(progress.totalTopics) ||
    progress.completedTopics > progress.totalTopics
  ) {
    throw new Error('Progress summary response does not match the track contract');
  }
  return {
    trackKey: progress.trackKey,
    completedTopics: progress.completedTopics,
    totalTopics: progress.totalTopics,
  };
}

function parseProgressSummary(value: unknown): LearnerProgressSummary {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Progress summary response does not match the contract');
  }
  const progress = value as Record<string, unknown>;
  if (
    !isProgressCount(progress.completedTopics) ||
    !isProgressCount(progress.totalTopics) ||
    progress.completedTopics > progress.totalTopics ||
    !Array.isArray(progress.tracks)
  ) {
    throw new Error('Progress summary response does not match the contract');
  }

  const tracks = progress.tracks.map(parseTrackProgress);
  const trackKeys = new Set(tracks.map(({ trackKey }) => trackKey));
  const completedTopics = tracks.reduce((total, track) => total + track.completedTopics, 0);
  const totalTopics = tracks.reduce((total, track) => total + track.totalTopics, 0);
  if (
    trackKeys.size !== tracks.length ||
    completedTopics !== progress.completedTopics ||
    totalTopics !== progress.totalTopics
  ) {
    throw new Error('Progress summary response does not match the contract');
  }

  return {
    completedTopics: progress.completedTopics,
    totalTopics: progress.totalTopics,
    tracks,
  };
}

async function fetchProgressSummary(): Promise<LearnerProgressSummary> {
  const response = await fetch('/api/v1/learn/progress', { credentials: 'same-origin' });
  if (!response.ok) {
    throw new ProgressSummaryApiError(response.status);
  }
  return parseProgressSummary(await response.json());
}

export function useProgressSummary(userId: string, enabled: boolean) {
  return useQuery({
    queryKey: ['progress-summary', userId],
    queryFn: fetchProgressSummary,
    enabled,
    staleTime: 30_000,
  });
}
