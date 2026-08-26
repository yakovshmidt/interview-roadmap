import { useQuery } from '@tanstack/react-query';

export type PublicTrack = {
  readonly key: string;
  readonly title: string;
  readonly topics: readonly PublicTopic[];
};

export type PublicTopic = {
  readonly key: string;
  readonly title: string;
  readonly summary: string;
  readonly position: number;
};

type TracksResponse = {
  readonly tracks: readonly PublicTrack[];
};

function isPublicTopic(value: unknown): value is PublicTopic {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const topic = value as Record<string, unknown>;
  return (
    typeof topic.key === 'string' &&
    typeof topic.title === 'string' &&
    typeof topic.summary === 'string' &&
    typeof topic.position === 'number'
  );
}

function isPublicTrack(value: unknown): value is PublicTrack {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const track = value as Record<string, unknown>;
  return (
    typeof track.key === 'string' &&
    typeof track.title === 'string' &&
    Array.isArray(track.topics) &&
    track.topics.every(isPublicTopic)
  );
}

function isTracksResponse(value: unknown): value is TracksResponse {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const tracks = (value as Record<string, unknown>).tracks;
  return Array.isArray(tracks) && tracks.every(isPublicTrack);
}

async function fetchPublicTracks(): Promise<readonly PublicTrack[]> {
  const response = await fetch('/api/v1/public/tracks');

  if (!response.ok) {
    throw new Error(`Track request failed with ${String(response.status)}`);
  }

  const body: unknown = await response.json();

  if (!isTracksResponse(body)) {
    throw new Error('Track response does not match the public catalogue contract');
  }

  return body.tracks;
}

export function usePublicTracks() {
  return useQuery({
    queryKey: ['public-tracks'],
    queryFn: fetchPublicTracks,
  });
}
