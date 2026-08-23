export type LearningMaterial = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
};

export type PracticeProblem = {
  readonly id: string;
  readonly title: string;
  readonly difficulty: 'Easy' | 'Medium';
  readonly url: string;
};

export type KnowledgeCheck = {
  readonly id: string;
  readonly question: string;
  readonly answer: string;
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
    title: 'Array and List',
    description: 'Compare access, insertion, deletion, and memory trade-offs.',
  },
];

export const practiceProblems: readonly PracticeProblem[] = [
  {
    id: 'problem-running-sum-of-1d-array',
    title: '1480. Running Sum of 1d Array',
    difficulty: 'Easy',
    url: 'https://leetcode.com/problems/running-sum-of-1d-array/',
  },
  {
    id: 'problem-plus-one',
    title: '66. Plus One',
    difficulty: 'Easy',
    url: 'https://leetcode.com/problems/plus-one/',
  },
  {
    id: 'problem-remove-duplicates-from-sorted-array',
    title: '26. Remove Duplicates from Sorted Array',
    difficulty: 'Easy',
    url: 'https://leetcode.com/problems/remove-duplicates-from-sorted-array/',
  },
  {
    id: 'problem-move-zeroes',
    title: '283. Move Zeroes',
    difficulty: 'Easy',
    url: 'https://leetcode.com/problems/move-zeroes/',
  },
  {
    id: 'problem-best-time-to-buy-and-sell-stock',
    title: '121. Best Time to Buy and Sell Stock',
    difficulty: 'Easy',
    url: 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock/',
  },
  {
    id: 'problem-reverse-linked-list',
    title: '206. Reverse Linked List',
    difficulty: 'Easy',
    url: 'https://leetcode.com/problems/reverse-linked-list/',
  },
  {
    id: 'problem-merge-intervals',
    title: '56. Merge Intervals',
    difficulty: 'Medium',
    url: 'https://leetcode.com/problems/merge-intervals/',
  },
];

export const knowledgeChecks: readonly KnowledgeCheck[] = [
  {
    id: 'quiz-array-access',
    question: 'What is the time complexity of accessing arr[k]?',
    answer: 'O(1)',
  },
  {
    id: 'quiz-array-insert',
    question: 'What is the time complexity of inserting at index i in a dynamic array?',
    answer: 'O(N)',
  },
  {
    id: 'quiz-list-delete-first',
    question: 'What is the time complexity of deleting the first linked-list node?',
    answer: 'O(1)',
  },
  {
    id: 'quiz-memory-efficiency',
    question: 'Which is more memory-efficient: an array or a linked list?',
    answer: 'It depends on the context.',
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

export const checkpointIds: readonly string[] = [
  ...learningMaterials.map(({ id }) => id),
  ...practiceProblems.map(({ id }) => id),
  ...knowledgeChecks.map(({ id }) => id),
];
