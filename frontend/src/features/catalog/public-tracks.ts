import { useQuery } from '@tanstack/react-query';

export type TrackSummary = {
  readonly key: string;
  readonly title: string;
  readonly topics: readonly TopicSummary[];
};

export type TopicSummary = {
  readonly key: string;
  readonly title: string;
  readonly summary: string;
  readonly position: number;
  readonly kind: 'SECTION' | 'MATERIAL';
  readonly availability: 'ACTIVE' | 'COMING_SOON';
  readonly children: readonly TopicSummary[];
};

type TracksResponse = {
  readonly tracks: readonly TrackSummary[];
};

function isTopicSummary(value: unknown): value is TopicSummary {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const topic = value as Record<string, unknown>;
  return (
    typeof topic.key === 'string' &&
    typeof topic.title === 'string' &&
    typeof topic.summary === 'string' &&
    typeof topic.position === 'number' &&
    (topic.kind === 'SECTION' || topic.kind === 'MATERIAL') &&
    (topic.availability === 'ACTIVE' || topic.availability === 'COMING_SOON') &&
    Array.isArray(topic.children) &&
    topic.children.every(isTopicSummary)
  );
}

function isTrackSummary(value: unknown): value is TrackSummary {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const track = value as Record<string, unknown>;
  return (
    typeof track.key === 'string' &&
    typeof track.title === 'string' &&
    Array.isArray(track.topics) &&
    track.topics.every(isTopicSummary)
  );
}

function isTracksResponse(value: unknown): value is TracksResponse {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const tracks = (value as Record<string, unknown>).tracks;
  return Array.isArray(tracks) && tracks.every(isTrackSummary);
}

export function parseTracksResponse(value: unknown): readonly TrackSummary[] {
  if (!isTracksResponse(value)) {
    throw new Error('Track response does not match the catalogue contract');
  }
  return value.tracks;
}

async function fetchPublicTracks(): Promise<readonly TrackSummary[]> {
  const response = await fetch('/api/v1/public/tracks');

  if (!response.ok) {
    throw new Error(`Track request failed with ${String(response.status)}`);
  }

  return parseTracksResponse(await response.json());
}

export function usePublicTracks() {
  return useQuery({
    queryKey: ['public-tracks'],
    queryFn: fetchPublicTracks,
  });
}
