import {
  buildRoadmapStages,
  type RoadmapEdge,
  type RoadmapNodePosition,
  type RoadmapTrack,
} from '../../roadmap/roadmap-graph';

const minimumCanvasWidth = 1120;
const minimumCanvasHeight = 720;
export const roadmapNodeWidth = 230;
export const roadmapNodeHeight = 112;
export const roadmapTerminalReserve = 130;
const horizontalGap = 40;
const verticalGap = 40;

export function roadmapCanvasDimensions(
  tracks: readonly RoadmapTrack[],
  edges: readonly RoadmapEdge[],
  nodes: readonly RoadmapNodePosition[],
) {
  const stages = buildRoadmapStages(tracks, edges);
  const stageCount = stages.length;
  const largestStage = Math.max(0, ...stages.map((stage) => stage.tracks.length));
  const widthForStages =
    roadmapTerminalReserve * 2 +
    stageCount * roadmapNodeWidth +
    Math.max(0, stageCount - 1) * horizontalGap;
  const heightForStages =
    roadmapTerminalReserve * 2 +
    largestStage * roadmapNodeHeight +
    Math.max(0, largestStage - 1) * verticalGap;
  const widthForStoredPositions = nodes.reduce(
    (width, node) => Math.max(width, node.x + roadmapNodeWidth + roadmapTerminalReserve),
    0,
  );
  const heightForStoredPositions = nodes.reduce(
    (height, node) => Math.max(height, node.y + roadmapNodeHeight + roadmapTerminalReserve),
    0,
  );
  return {
    width: Math.max(minimumCanvasWidth, widthForStages, widthForStoredPositions),
    height: Math.max(minimumCanvasHeight, heightForStages, heightForStoredPositions),
  };
}

export function createDefaultRoadmapPositions(
  tracks: readonly RoadmapTrack[],
  edges: readonly RoadmapEdge[],
): ReadonlyMap<string, RoadmapNodePosition> {
  const stages = buildRoadmapStages(tracks, edges);
  const { width, height } = roadmapCanvasDimensions(tracks, edges, []);
  const positions = new Map<string, RoadmapNodePosition>();
  stages.forEach((stage, stageIndex) => {
    stage.tracks.forEach((track, trackIndex) => {
      const x = roadmapTerminalReserve + stageIndex * (roadmapNodeWidth + horizontalGap);
      const y =
        stage.tracks.length === 1
          ? (height - roadmapNodeHeight) / 2
          : roadmapTerminalReserve + trackIndex * (roadmapNodeHeight + verticalGap);
      positions.set(track.key, {
        trackKey: track.key,
        x: Math.round(Math.min(x, width - roadmapNodeWidth - roadmapTerminalReserve)),
        y: Math.round(Math.min(y, height - roadmapNodeHeight - roadmapTerminalReserve)),
      });
    });
  });
  return positions;
}
