import { describe, expect, it } from 'vitest';

import type { RoadmapEdge } from '../../roadmap/roadmap-graph';
import { createDefaultRoadmapPositions, roadmapCanvasDimensions } from './admin-roadmap-layout';

describe('admin roadmap canvas layout', () => {
  it('expands horizontally for a long sequential roadmap', () => {
    const tracks = [
      { key: 'algorithms', title: 'Algorithms' },
      { key: 'system-design', title: 'System Design' },
      { key: 'behavioral', title: 'Behavioral' },
      { key: 'cv', title: 'CV' },
      { key: 'job-search', title: 'Job Search' },
    ];
    const edges: readonly RoadmapEdge[] = [
      { fromTrackKey: 'algorithms', toTrackKey: 'system-design' },
      { fromTrackKey: 'system-design', toTrackKey: 'behavioral' },
      { fromTrackKey: 'behavioral', toTrackKey: 'cv' },
      { fromTrackKey: 'cv', toTrackKey: 'job-search' },
    ];

    expect(roadmapCanvasDimensions(tracks, edges, [])).toEqual({ width: 1570, height: 720 });
  });

  it('expands vertically without overlapping a large parallel stage', () => {
    const tracks = ['algorithms', 'system-design', 'behavioral', 'cv', 'job-search'].map((key) => ({
      key,
    }));
    const dimensions = roadmapCanvasDimensions(tracks, [], []);
    const positions = [...createDefaultRoadmapPositions(tracks, []).values()];

    expect(dimensions).toEqual({ width: 1120, height: 980 });
    expect(positions.map(({ y }) => y)).toEqual([130, 282, 434, 586, 738]);
  });

  it('keeps manually positioned cards and the End terminal inside the canvas', () => {
    expect(
      roadmapCanvasDimensions([{ key: 'cv' }], [], [{ trackKey: 'cv', x: 1800, y: 1200 }]),
    ).toEqual({ width: 2160, height: 1442 });
  });
});
