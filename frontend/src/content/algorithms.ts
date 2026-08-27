export type LearningMaterial = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly path?: string;
};

export type ReadingOnlyMaterial = LearningMaterial & {
  readonly trackKey: string;
  readonly topicKey: string;
  readonly version: number;
  readonly section: string;
  readonly next: {
    readonly title: string;
    readonly path: string;
  };
};

export const readingOnlyMaterials: readonly ReadingOnlyMaterial[] = [
  {
    id: 'material-leetcode-problem-solving',
    title: 'How to Solve LeetCode Problems Effectively',
    description: 'A repeatable way to understand, plan, implement, and review a solution.',
    path: '/algorithms/leetcode-problem-solving',
    trackKey: 'algorithms',
    topicKey: 'leetcode-problem-solving',
    version: 1,
    section: 'Interview foundations',
    next: {
      title: 'Arrays & Lists',
      path: '/algorithms/arrays-and-lists',
    },
  },
];

export const learningMaterials: readonly LearningMaterial[] = [
  ...readingOnlyMaterials,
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

export const foundationCheckpointIds = learningMaterials.map(({ id }) => id);
