export const arraysAndListsArticleId = 'material-array-list';

export type PracticeProblem = {
  readonly id: string;
  readonly title: string;
  readonly sourceGroup: 'Easy' | 'Medium' | 'Hard';
  readonly requirement: 'Required' | 'Optional';
  readonly url: string;
  readonly note?: string;
};

export type KnowledgeCheck = {
  readonly id: string;
  readonly question: string;
  readonly answer: string;
};

export type ExtraResource = {
  readonly title: string;
  readonly url: string;
};

export const arraysAndListsPracticeProblems: readonly PracticeProblem[] = [
  {
    id: 'problem-running-sum-of-1d-array',
    title: '1480. Running Sum of 1d Array',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/running-sum-of-1d-array/',
  },
  {
    id: 'problem-plus-one',
    title: '66. Plus One',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/plus-one/',
  },
  {
    id: 'problem-remove-duplicates-from-sorted-array',
    title: '26. Remove Duplicates from Sorted Array',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/remove-duplicates-from-sorted-array/',
  },
  {
    id: 'problem-move-zeroes',
    title: '283. Move Zeroes',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/move-zeroes/',
  },
  {
    id: 'problem-best-time-to-buy-and-sell-stock',
    title: '121. Best Time to Buy and Sell Stock',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock/',
  },
  {
    id: 'problem-reverse-linked-list',
    title: '206. Reverse Linked List',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/reverse-linked-list/',
  },
  {
    id: 'problem-merge-intervals',
    title: '56. Merge Intervals',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/merge-intervals/',
  },
];

export const arraysAndListsKnowledgeChecks: readonly KnowledgeCheck[] = [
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

export const arraysAndListsRequiredCheckpointIds: readonly string[] = [
  arraysAndListsArticleId,
  ...arraysAndListsPracticeProblems
    .filter(({ requirement }) => requirement === 'Required')
    .map(({ id }) => id),
  ...arraysAndListsKnowledgeChecks.map(({ id }) => id),
];

export const arraysAndListsOptionalCheckpointIds: readonly string[] = arraysAndListsPracticeProblems
  .filter(({ requirement }) => requirement === 'Optional')
  .map(({ id }) => id);

export const arraysAndListsCheckpointIds: readonly string[] = [
  ...arraysAndListsRequiredCheckpointIds,
  ...arraysAndListsOptionalCheckpointIds,
];

export const arraysAndListsArticleSections = [
  { id: 'arrays', label: 'Arrays' },
  { id: 'linked-lists', label: 'Linked lists' },
  { id: 'arrays-vs-lists', label: 'Arrays vs. lists' },
] as const;

export const arraysAndListsOutroSections = [{ id: 'wrapping-up', label: 'Wrapping up' }] as const;

export const arraysAndListsExtraResources: readonly ExtraResource[] = [];
