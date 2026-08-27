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
  readingOnlyMaterial(
    'leetcode-problem-solving',
    'How to Solve LeetCode Problems Effectively',
    'A repeatable way to understand, plan, implement, and review a solution.',
    'Interview foundations',
    'Time Complexity and Big O Notation',
    'time-complexity',
  ),
  readingOnlyMaterial(
    'time-complexity',
    'Time Complexity and Big O Notation',
    'Learn how algorithm runtime grows with input size using Big O, case analysis, and amortized complexity.',
    'Interview foundations',
    'Space Complexity',
    'space-complexity',
  ),
  readingOnlyMaterial(
    'space-complexity',
    'Space Complexity',
    "Measure an algorithm's memory usage and reason about auxiliary space and time-space trade-offs.",
    'Interview foundations',
    'Coding Mocks',
    'coding-mocks',
  ),
  readingOnlyMaterial(
    'coding-mocks',
    'Coding Mocks',
    'Run realistic two-way coding mocks and practise both the interviewer and interviewee roles.',
    'Interview foundations',
    'Arrays & Lists',
    'arrays-and-lists',
  ),
  readingOnlyMaterial(
    'map',
    'Map',
    'Understand map implementations, their complexity, and the interview patterns built on key-value lookup.',
    'Data structures',
    'Stack and Queue',
    'stack-and-queue',
  ),
  readingOnlyMaterial(
    'stack-and-queue',
    'Stack and Queue',
    'Learn stacks, queues, deques, and the monotonic structures used in common interview patterns.',
    'Data structures',
    'Heap (Priority Queue)',
    'heap-priority-queue',
  ),
  readingOnlyMaterial(
    'heap-priority-queue',
    'Heap (Priority Queue)',
    'Use min-heaps and max-heaps to maintain priority and retrieve extreme values efficiently.',
    'Data structures',
    'Trees',
    'trees',
  ),
  readingOnlyMaterial(
    'trees',
    'Trees',
    'Explore tree structure, DFS and BFS traversals, binary search trees, and their complexity.',
    'Data structures',
    'Graphs',
    'graphs',
  ),
  readingOnlyMaterial(
    'graphs',
    'Graphs',
    'Represent and traverse graphs, find shortest paths, order dependencies, and detect cycles.',
    'Data structures',
    'Tries (Prefix Trees)',
    'tries',
  ),
  readingOnlyMaterial(
    'tries',
    'Tries (Prefix Trees)',
    'Build prefix trees for efficient word insertion, lookup, deletion, and prefix search.',
    'Data structures',
    'Backtracking',
    'backtracking',
  ),
  readingOnlyMaterial(
    'backtracking',
    'Backtracking',
    'Explore choices systematically with choose, explore, unchoose, and early pruning.',
    'Problem-solving patterns',
    'Greedy',
    'greedy',
  ),
  readingOnlyMaterial(
    'greedy',
    'Greedy',
    'Recognize when locally optimal choices produce a globally optimal solution.',
    'Problem-solving patterns',
    'Dynamic Programming',
    'dynamic-programming',
  ),
  readingOnlyMaterial(
    'dynamic-programming',
    'Dynamic Programming (optional)',
    'Solve overlapping subproblems once and reuse their results across common dynamic-programming patterns.',
    'Problem-solving patterns',
    'Algorithms roadmap',
    '/#algorithms',
  ),
];

export const learningMaterials: readonly LearningMaterial[] = readingOnlyMaterials.slice(0, 3);

export const upcomingTopics: readonly string[] = [
  'Map',
  'Stack and Queue',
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

export function hasTopicReader(topicKey: string): boolean {
  return (
    topicKey === 'arrays-and-lists' ||
    readingOnlyMaterials.some((material) => material.topicKey === topicKey)
  );
}

function readingOnlyMaterial(
  topicKey: string,
  title: string,
  description: string,
  section: string,
  nextTitle: string,
  nextTopicKey: string,
): ReadingOnlyMaterial {
  const nextPath = nextTopicKey.startsWith('/') ? nextTopicKey : `/algorithms/${nextTopicKey}`;

  return {
    id: `material-${topicKey}`,
    title,
    description,
    path: `/algorithms/${topicKey}`,
    trackKey: 'algorithms',
    topicKey,
    version: 1,
    section,
    next: {
      title: nextTitle,
      path: nextPath,
    },
  };
}
