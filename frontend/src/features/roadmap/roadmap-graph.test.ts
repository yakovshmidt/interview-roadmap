import { describe, expect, it } from 'vitest';

import {
  buildRoadmapStages,
  canConnectRoadmapTracks,
  hasCompleteRoadmapPath,
  parseRoadmapGraph,
  parseRoadmapNodePositions,
  parseRoadmapTerminalConnections,
  roadmapEndpoints,
  sameRoadmapEdges,
  sameRoadmapNodePositions,
  sortRoadmapEdges,
  type RoadmapEdge,
} from './roadmap-graph';

const tracks = [
  { key: 'algorithms', title: 'Algorithms' },
  { key: 'system-design', title: 'System Design' },
  { key: 'behavioral', title: 'Behavioral' },
  { key: 'cv', title: 'CV' },
  { key: 'job-search', title: 'Job Search' },
] as const;

describe('roadmap graph', () => {
  it('lays out sequential, parallel, and converging tracks by dependency depth', () => {
    const edges: readonly RoadmapEdge[] = [
      { fromTrackKey: 'algorithms', toTrackKey: 'system-design' },
      { fromTrackKey: 'system-design', toTrackKey: 'behavioral' },
      { fromTrackKey: 'system-design', toTrackKey: 'cv' },
      { fromTrackKey: 'behavioral', toTrackKey: 'job-search' },
      { fromTrackKey: 'cv', toTrackKey: 'job-search' },
    ];

    expect(
      buildRoadmapStages(tracks, edges).map(({ tracks }) => tracks.map(({ key }) => key)),
    ).toEqual([['algorithms'], ['system-design'], ['behavioral', 'cv'], ['job-search']]);
  });

  it('keeps unconnected tracks in the first parallel stage', () => {
    expect(buildRoadmapStages(tracks.slice(0, 2), [])).toEqual([
      { position: 0, tracks: tracks.slice(0, 2) },
    ]);
  });

  it('rejects duplicate, self-referencing, and cyclic connections', () => {
    const edges: readonly RoadmapEdge[] = [
      { fromTrackKey: 'algorithms', toTrackKey: 'system-design' },
      { fromTrackKey: 'system-design', toTrackKey: 'cv' },
    ];

    expect(canConnectRoadmapTracks(edges, 'algorithms', 'system-design')).toBe(false);
    expect(canConnectRoadmapTracks(edges, 'cv', 'cv')).toBe(false);
    expect(canConnectRoadmapTracks(edges, 'cv', 'algorithms')).toBe(false);
    expect(canConnectRoadmapTracks(edges, 'algorithms', 'cv')).toBe(true);
  });

  it('parses valid graph responses and rejects malformed or duplicate edges', () => {
    expect(
      parseRoadmapGraph({
        edges: [{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }],
      }),
    ).toEqual([{ fromTrackKey: 'algorithms', toTrackKey: 'cv' }]);
    expect(() => parseRoadmapGraph({ edges: [{ fromTrackKey: '', toTrackKey: 'cv' }] })).toThrow(
      /edge contract/,
    );
    expect(() =>
      parseRoadmapGraph({
        edges: [
          { fromTrackKey: 'algorithms', toTrackKey: 'cv' },
          { fromTrackKey: 'algorithms', toTrackKey: 'cv' },
        ],
      }),
    ).toThrow(/duplicate/);
    expect(() => parseRoadmapNodePositions({ nodes: [{ trackKey: 'cv', x: 5001, y: 4 }] })).toThrow(
      /node contract/,
    );
  });

  it('sorts and compares edge sets without depending on server order', () => {
    const first = { fromTrackKey: 'system-design', toTrackKey: 'cv' };
    const second = { fromTrackKey: 'algorithms', toTrackKey: 'system-design' };

    expect(sortRoadmapEdges([first, second], tracks)).toEqual([second, first]);
    expect(sameRoadmapEdges([first, second], [second, first])).toBe(true);
    expect(sameRoadmapEdges([first], [second])).toBe(false);
  });

  it('parses and compares persisted canvas positions', () => {
    const nodes = parseRoadmapNodePositions({
      nodes: [
        { trackKey: 'algorithms', x: 120, y: 80 },
        { trackKey: 'cv', x: 520, y: 300 },
      ],
    });

    expect(nodes).toHaveLength(2);
    expect(
      sameRoadmapNodePositions(nodes, [
        { trackKey: 'cv', x: 520, y: 300 },
        { trackKey: 'algorithms', x: 120, y: 80 },
      ]),
    ).toBe(true);
    expect(() =>
      parseRoadmapNodePositions({
        nodes: [
          { trackKey: 'cv', x: 1, y: 2 },
          { trackKey: 'cv', x: 3, y: 4 },
        ],
      }),
    ).toThrow(/duplicate/);
  });

  it('requires one start and one end while allowing parallel branches', () => {
    const validEdges: readonly RoadmapEdge[] = [
      { fromTrackKey: 'algorithms', toTrackKey: 'system-design' },
      { fromTrackKey: 'system-design', toTrackKey: 'behavioral' },
      { fromTrackKey: 'system-design', toTrackKey: 'cv' },
      { fromTrackKey: 'behavioral', toTrackKey: 'job-search' },
      { fromTrackKey: 'cv', toTrackKey: 'job-search' },
    ];

    expect(roadmapEndpoints(tracks, validEdges)).toEqual({
      starts: ['algorithms'],
      ends: ['job-search'],
      valid: true,
    });
    expect(roadmapEndpoints(tracks.slice(0, 2), []).valid).toBe(false);
  });

  it('parses explicit terminal connections and supports fan-out and convergence', () => {
    expect(
      parseRoadmapTerminalConnections({
        startTrackKeys: ['algorithms', 'system-design'],
        endTrackKeys: ['behavioral', 'cv'],
      }),
    ).toEqual({
      startTrackKeys: ['algorithms', 'system-design'],
      endTrackKeys: ['behavioral', 'cv'],
    });
    expect(() =>
      parseRoadmapTerminalConnections({
        startTrackKeys: ['algorithms', 'algorithms'],
        endTrackKeys: ['cv'],
      }),
    ).toThrow(/duplicates/);
  });

  it('requires every track to sit on a path between the terminal nodes', () => {
    const pathTracks = tracks.slice(0, 4);
    const edges: readonly RoadmapEdge[] = [
      { fromTrackKey: 'algorithms', toTrackKey: 'behavioral' },
      { fromTrackKey: 'system-design', toTrackKey: 'cv' },
    ];

    expect(
      hasCompleteRoadmapPath(pathTracks, edges, {
        startTrackKeys: ['algorithms', 'system-design'],
        endTrackKeys: ['behavioral', 'cv'],
      }),
    ).toBe(true);
    expect(
      hasCompleteRoadmapPath(pathTracks, edges, {
        startTrackKeys: ['algorithms'],
        endTrackKeys: ['behavioral', 'cv'],
      }),
    ).toBe(false);
  });
});
