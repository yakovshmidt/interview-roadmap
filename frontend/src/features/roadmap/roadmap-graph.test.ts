import { describe, expect, it } from 'vitest';

import type { RoadmapEdge } from '../../generated/api';
import {
  buildRoadmapStages,
  canConnectRoadmapTracks,
  parseRoadmapGraph,
  sameRoadmapEdges,
  sortRoadmapEdges,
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
  });

  it('sorts and compares edge sets without depending on server order', () => {
    const first = { fromTrackKey: 'system-design', toTrackKey: 'cv' };
    const second = { fromTrackKey: 'algorithms', toTrackKey: 'system-design' };

    expect(sortRoadmapEdges([first, second], tracks)).toEqual([second, first]);
    expect(sameRoadmapEdges([first, second], [second, first])).toBe(true);
    expect(sameRoadmapEdges([first], [second])).toBe(false);
  });
});
