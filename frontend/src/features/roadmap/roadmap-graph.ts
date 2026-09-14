export type RoadmapEdge = {
  readonly fromTrackKey: string;
  readonly toTrackKey: string;
};

export type RoadmapNodePosition = {
  readonly trackKey: string;
  readonly x: number;
  readonly y: number;
};

export type RoadmapTerminalConnections = {
  readonly startTrackKeys: readonly string[];
  readonly endTrackKeys: readonly string[];
};

export type RoadmapTrack = {
  readonly key: string;
};

export type RoadmapStage<Track extends RoadmapTrack> = {
  readonly position: number;
  readonly tracks: readonly Track[];
};

export function parseRoadmapGraph(value: unknown): readonly RoadmapEdge[] {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Roadmap graph response does not match the contract');
  }
  const edges = (value as Record<string, unknown>).edges;
  if (!Array.isArray(edges)) {
    throw new Error('Roadmap graph response does not match the contract');
  }

  const parsed = edges.map((value: unknown) => {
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

  const identities = new Set(parsed.map(edgeIdentity));
  if (identities.size !== parsed.length) {
    throw new Error('Roadmap graph response contains duplicate edges');
  }
  return parsed;
}

export function parseRoadmapNodePositions(value: unknown): readonly RoadmapNodePosition[] {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Roadmap graph response does not match the contract');
  }
  const nodes = (value as Record<string, unknown>).nodes;
  if (nodes === undefined) return [];
  if (!Array.isArray(nodes)) {
    throw new Error('Roadmap graph response does not match the node contract');
  }
  const parsed = nodes.map((value: unknown) => {
    if (typeof value !== 'object' || value === null) {
      throw new Error('Roadmap graph response does not match the node contract');
    }
    const node = value as Record<string, unknown>;
    if (
      typeof node.trackKey !== 'string' ||
      node.trackKey.length === 0 ||
      typeof node.x !== 'number' ||
      !Number.isSafeInteger(node.x) ||
      node.x < 0 ||
      node.x > 5000 ||
      typeof node.y !== 'number' ||
      !Number.isSafeInteger(node.y) ||
      node.y < 0 ||
      node.y > 5000
    ) {
      throw new Error('Roadmap graph response does not match the node contract');
    }
    return { trackKey: node.trackKey, x: node.x, y: node.y };
  });
  if (new Set(parsed.map(({ trackKey }) => trackKey)).size !== parsed.length) {
    throw new Error('Roadmap graph response contains duplicate nodes');
  }
  return parsed;
}

export function parseRoadmapTerminalConnections(value: unknown): RoadmapTerminalConnections {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Roadmap graph response does not match the contract');
  }
  const response = value as Record<string, unknown>;
  if (response.startTrackKeys === undefined && response.endTrackKeys === undefined) {
    const edges = parseRoadmapGraph(value);
    const positionedKeys = Array.isArray(response.nodes)
      ? response.nodes.flatMap((node) => {
          if (typeof node !== 'object' || node === null) return [];
          const trackKey = (node as Record<string, unknown>).trackKey;
          return typeof trackKey === 'string' && trackKey.length > 0 ? [trackKey] : [];
        })
      : [];
    const keys = new Set([
      ...positionedKeys,
      ...edges.flatMap(({ fromTrackKey, toTrackKey }) => [fromTrackKey, toTrackKey]),
    ]);
    const incoming = new Set(edges.map(({ toTrackKey }) => toTrackKey));
    const outgoing = new Set(edges.map(({ fromTrackKey }) => fromTrackKey));
    return {
      startTrackKeys: [...keys].filter((key) => !incoming.has(key)),
      endTrackKeys: [...keys].filter((key) => !outgoing.has(key)),
    };
  }
  return {
    startTrackKeys: parseTerminalTrackKeys(response.startTrackKeys, 'Start'),
    endTrackKeys: parseTerminalTrackKeys(response.endTrackKeys, 'End'),
  };
}

export function buildRoadmapStages<Track extends RoadmapTrack>(
  tracks: readonly Track[],
  edges: readonly RoadmapEdge[],
): readonly RoadmapStage<Track>[] {
  const trackByKey = new Map(tracks.map((track) => [track.key, track]));
  const successors = new Map(tracks.map((track) => [track.key, [] as string[]]));
  const incomingCount = new Map(tracks.map((track) => [track.key, 0]));
  const depth = new Map(tracks.map((track) => [track.key, 0]));

  for (const edge of edges) {
    if (!trackByKey.has(edge.fromTrackKey) || !trackByKey.has(edge.toTrackKey)) continue;
    successors.get(edge.fromTrackKey)?.push(edge.toTrackKey);
    incomingCount.set(edge.toTrackKey, (incomingCount.get(edge.toTrackKey) ?? 0) + 1);
  }

  const queue = tracks.filter((track) => incomingCount.get(track.key) === 0).map(({ key }) => key);
  let visited = 0;
  for (let cursor = 0; cursor < queue.length; cursor += 1) {
    const trackKey = queue[cursor];
    if (trackKey === undefined) continue;
    visited += 1;
    for (const successor of successors.get(trackKey) ?? []) {
      depth.set(successor, Math.max(depth.get(successor) ?? 0, (depth.get(trackKey) ?? 0) + 1));
      const remaining = (incomingCount.get(successor) ?? 0) - 1;
      incomingCount.set(successor, remaining);
      if (remaining === 0) queue.push(successor);
    }
  }

  if (visited !== tracks.length) {
    return [{ position: 0, tracks }];
  }

  const tracksByDepth = new Map<number, Track[]>();
  for (const track of tracks) {
    const position = depth.get(track.key) ?? 0;
    tracksByDepth.set(position, [...(tracksByDepth.get(position) ?? []), track]);
  }
  return [...tracksByDepth.entries()]
    .sort(([left], [right]) => left - right)
    .map(([position, stageTracks]) => ({ position, tracks: stageTracks }));
}

export function canConnectRoadmapTracks(
  edges: readonly RoadmapEdge[],
  fromTrackKey: string,
  toTrackKey: string,
): boolean {
  if (
    fromTrackKey === toTrackKey ||
    edges.some((edge) => edge.fromTrackKey === fromTrackKey && edge.toTrackKey === toTrackKey)
  ) {
    return false;
  }

  const successors = new Map<string, string[]>();
  for (const edge of edges) {
    successors.set(edge.fromTrackKey, [
      ...(successors.get(edge.fromTrackKey) ?? []),
      edge.toTrackKey,
    ]);
  }
  const pending = [toTrackKey];
  const visited = new Set<string>();
  while (pending.length > 0) {
    const current = pending.pop();
    if (current === undefined || visited.has(current)) continue;
    if (current === fromTrackKey) return false;
    visited.add(current);
    pending.push(...(successors.get(current) ?? []));
  }
  return true;
}

export function sortRoadmapEdges(
  edges: readonly RoadmapEdge[],
  tracks: readonly RoadmapTrack[],
): readonly RoadmapEdge[] {
  const position = new Map(tracks.map((track, index) => [track.key, index]));
  return [...edges].sort(
    (left, right) =>
      (position.get(left.fromTrackKey) ?? Number.MAX_SAFE_INTEGER) -
        (position.get(right.fromTrackKey) ?? Number.MAX_SAFE_INTEGER) ||
      (position.get(left.toTrackKey) ?? Number.MAX_SAFE_INTEGER) -
        (position.get(right.toTrackKey) ?? Number.MAX_SAFE_INTEGER),
  );
}

export function sameRoadmapEdges(
  left: readonly RoadmapEdge[],
  right: readonly RoadmapEdge[],
): boolean {
  if (left.length !== right.length) return false;
  const rightIdentities = new Set(right.map(edgeIdentity));
  return left.every((edge) => rightIdentities.has(edgeIdentity(edge)));
}

export function sameRoadmapNodePositions(
  left: readonly RoadmapNodePosition[],
  right: readonly RoadmapNodePosition[],
): boolean {
  if (left.length !== right.length) return false;
  const rightByKey = new Map(right.map((node) => [node.trackKey, node]));
  return left.every((node) => {
    const candidate = rightByKey.get(node.trackKey);
    return candidate?.x === node.x && candidate.y === node.y;
  });
}

export function roadmapEndpoints(
  tracks: readonly RoadmapTrack[],
  edges: readonly RoadmapEdge[],
): {
  readonly starts: readonly string[];
  readonly ends: readonly string[];
  readonly valid: boolean;
} {
  const keys = tracks.map(({ key }) => key);
  if (keys.length === 0) return { starts: [], ends: [], valid: false };
  const incoming = new Set(edges.map(({ toTrackKey }) => toTrackKey));
  const outgoing = new Set(edges.map(({ fromTrackKey }) => fromTrackKey));
  const starts = keys.filter((key) => !incoming.has(key));
  const ends = keys.filter((key) => !outgoing.has(key));
  return {
    starts,
    ends,
    valid: keys.length === 1 || (starts.length === 1 && ends.length === 1),
  };
}

export function hasCompleteRoadmapPath(
  tracks: readonly RoadmapTrack[],
  edges: readonly RoadmapEdge[],
  terminals: RoadmapTerminalConnections,
): boolean {
  const trackKeys = new Set(tracks.map(({ key }) => key));
  if (trackKeys.size === 0) return false;
  if (
    terminals.startTrackKeys.length === 0 ||
    terminals.endTrackKeys.length === 0 ||
    terminals.startTrackKeys.some((key) => !trackKeys.has(key)) ||
    terminals.endTrackKeys.some((key) => !trackKeys.has(key))
  ) {
    return false;
  }
  const tracksWithIncoming = new Set(edges.map(({ toTrackKey }) => toTrackKey));
  const tracksWithOutgoing = new Set(edges.map(({ fromTrackKey }) => fromTrackKey));
  if (
    terminals.startTrackKeys.some((key) => tracksWithIncoming.has(key)) ||
    terminals.endTrackKeys.some((key) => tracksWithOutgoing.has(key))
  ) {
    return false;
  }
  return (
    reachesAllTracks(edges, terminals.startTrackKeys, trackKeys, false) &&
    reachesAllTracks(edges, terminals.endTrackKeys, trackKeys, true)
  );
}

function parseTerminalTrackKeys(value: unknown, terminal: string): readonly string[] {
  if (!Array.isArray(value) || value.some((key) => typeof key !== 'string' || key.length === 0)) {
    throw new Error(`${terminal} terminal connections do not match the contract`);
  }
  const keys = value as string[];
  if (new Set(keys).size !== keys.length) {
    throw new Error(`${terminal} terminal connections contain duplicates`);
  }
  return keys;
}

function reachesAllTracks(
  edges: readonly RoadmapEdge[],
  roots: readonly string[],
  trackKeys: ReadonlySet<string>,
  reverse: boolean,
): boolean {
  const adjacency = new Map<string, string[]>();
  edges.forEach((edge) => {
    const from = reverse ? edge.toTrackKey : edge.fromTrackKey;
    const to = reverse ? edge.fromTrackKey : edge.toTrackKey;
    adjacency.set(from, [...(adjacency.get(from) ?? []), to]);
  });
  const reached = new Set<string>();
  const pending = [...roots];
  while (pending.length > 0) {
    const current = pending.pop();
    if (current === undefined || reached.has(current)) continue;
    reached.add(current);
    pending.push(...(adjacency.get(current) ?? []));
  }
  return [...trackKeys].every((key) => reached.has(key));
}

function edgeIdentity(edge: RoadmapEdge) {
  return `${edge.fromTrackKey}\u0000${edge.toTrackKey}`;
}
