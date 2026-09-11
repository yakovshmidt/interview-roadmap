export type LearningMaterial = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly path?: string;
};

export type ReadingOnlyMaterial = LearningMaterial & {
  readonly trackKey: string;
  readonly topicKey: string;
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
    'Arrays & Lists',
    'arrays-and-lists',
  ),
  readingOnlyMaterial(
    'map',
    'Map',
    'Understand map implementations, their complexity, and the interview patterns built on key-value lookup.',
    'Arrays, strings and hashing',
    'Stack and Queue',
    'stack-and-queue',
  ),
  readingOnlyMaterial(
    'stack-and-queue',
    'Stack and Queue',
    'Learn stacks, queues, deques, and the monotonic structures used in common interview patterns.',
    'Stacks, queues and heaps',
    'Heap (Priority Queue)',
    'heap-priority-queue',
  ),
  readingOnlyMaterial(
    'heap-priority-queue',
    'Heap (Priority Queue)',
    'Use min-heaps and max-heaps to maintain priority and retrieve extreme values efficiently.',
    'Stacks, queues and heaps',
    'Backtracking',
    'backtracking',
  ),
  readingOnlyMaterial(
    'backtracking',
    'Backtracking',
    'Explore choices systematically with choose, explore, unchoose, and early pruning.',
    'Recursion and exhaustive search',
    'Trees',
    'trees',
  ),
  readingOnlyMaterial(
    'trees',
    'Trees',
    'Explore tree structure, DFS and BFS traversals, binary search trees, and their complexity.',
    'Trees and tries',
    'Tries (Prefix Trees)',
    'tries',
  ),
  readingOnlyMaterial(
    'tries',
    'Tries (Prefix Trees)',
    'Build prefix trees for efficient word insertion, lookup, deletion, and prefix search.',
    'Trees and tries',
    'Graphs',
    'graphs',
  ),
  readingOnlyMaterial(
    'graphs',
    'Graphs',
    'Represent and traverse graphs, find shortest paths, order dependencies, and detect cycles.',
    'Graphs',
    'Greedy',
    'greedy',
  ),
  readingOnlyMaterial(
    'greedy',
    'Greedy',
    'Recognize when locally optimal choices produce a globally optimal solution.',
    'Optimization techniques',
    'Dynamic Programming',
    'dynamic-programming',
  ),
  readingOnlyMaterial(
    'dynamic-programming',
    'Dynamic Programming (optional)',
    'Solve overlapping subproblems once and reuse their results across common dynamic-programming patterns.',
    'Optimization techniques',
    'Coding Mocks',
    'coding-mocks',
  ),
  readingOnlyMaterial(
    'coding-mocks',
    'Coding Mocks',
    'Run realistic two-way coding mocks and practise both the interviewer and interviewee roles.',
    'Interview practice',
    'Algorithms roadmap',
    '/roadmap/algorithms',
  ),
];

export const learningMaterials: readonly LearningMaterial[] = readingOnlyMaterials.slice(0, 3);

export const upcomingTopics: readonly string[] = [
  'Map',
  'Strings',
  'Stack and Queue',
  'Heap (Priority Queue)',
  'Backtracking',
  'Trees',
  'Tries (Prefix Trees)',
  'Graphs',
  'Greedy',
  'Dynamic Programming (optional)',
  'Coding Mocks',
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
    section,
    next: {
      title: nextTitle,
      path: nextPath,
    },
  };
}
