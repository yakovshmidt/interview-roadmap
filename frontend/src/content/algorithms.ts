import {
  arraysAndListsCheckpointIds,
  arraysAndListsRequiredCheckpointIds,
} from './arrays-and-lists';

export type LearningMaterial = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly path?: string;
};

export const learningMaterials: readonly LearningMaterial[] = [
  {
    id: 'material-effective-leetcode',
    title: 'How to Solve LeetCode Problems Effectively',
    description: 'A repeatable way to understand, plan, implement, and review a solution.',
  },
  {
    id: 'material-time-complexity',
    title: 'Time Complexity and Big O Notation',
    description: 'Learn how running time grows as the input becomes larger.',
  },
  {
    id: 'material-space-complexity',
    title: 'Space Complexity',
    description: 'Account for auxiliary memory and the data held by an algorithm.',
  },
  {
    id: 'material-array-list',
    title: 'Arrays & Lists',
    description: 'Open the topic to read, practise, and review the knowledge check.',
    path: '/algorithms/arrays-and-lists',
  },
];

export const upcomingTopics: readonly string[] = [
  'Stack and Queue',
  'Map',
  'Heap (Priority Queue)',
  'Trees',
  'Graphs',
  'Tries (Prefix Trees)',
  'Backtracking',
  'Greedy',
  'Dynamic Programming (optional)',
  'Strings',
];

const foundationCheckpointIds = learningMaterials
  .filter(({ path }) => path === undefined)
  .map(({ id }) => id);

export const roadmapCheckpointIds: readonly string[] = [
  ...foundationCheckpointIds,
  ...arraysAndListsRequiredCheckpointIds,
];

export const allCheckpointIds: readonly string[] = [
  ...new Set([...roadmapCheckpointIds, ...arraysAndListsCheckpointIds]),
];
