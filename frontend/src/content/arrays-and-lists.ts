export const arraysAndListsArticleId = 'material-array-list';

export type PracticeProblem = {
  readonly id: string;
  readonly title: string;
  readonly sourceGroup: 'Easy' | 'Medium' | 'Hard';
  readonly requirement: 'Required' | 'Recommended' | 'Optional';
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
    id: 'problem-remove-duplicates-from-sorted-array',
    title: '26. Remove Duplicates from Sorted Array',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/remove-duplicates-from-sorted-array/description/',
  },
  {
    id: 'problem-plus-one',
    title: '66. Plus One',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/plus-one/description/',
  },
  {
    id: 'problem-best-time-to-buy-and-sell-stock',
    title: '121. Best Time to Buy and Sell Stock',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock/',
  },
  {
    id: 'problem-single-number',
    title: '136. Single Number',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/single-number/',
  },
  {
    id: 'problem-running-sum-of-1d-array',
    title: '1480. Running Sum of 1d Array',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/running-sum-of-1d-array/description/',
  },
  {
    id: 'problem-move-zeroes',
    title: '283. Move Zeroes',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/move-zeroes/',
  },
  {
    id: 'problem-kth-missing-positive-number',
    title: '1539. Kth Missing Positive Number',
    sourceGroup: 'Easy',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/kth-missing-positive-number/description/',
  },
  {
    id: 'problem-3sum',
    title: '15. 3Sum',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/3sum/description/',
    note: 'A classic two-pointer problem. This pattern is not covered yet, but you can learn it independently.',
  },
  {
    id: 'problem-merge-intervals',
    title: '56. Merge Intervals',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/merge-intervals/description/',
  },
  {
    id: 'problem-merge-sorted-array',
    title: '88. Merge Sorted Array',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/merge-sorted-array/description/',
  },
  {
    id: 'problem-kth-largest-element-in-an-array',
    title: '215. Kth Largest Element in an Array',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/kth-largest-element-in-an-array/description/',
  },
  {
    id: 'problem-top-k-frequent-elements',
    title: '347. Top K Frequent Elements',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/top-k-frequent-elements/description/',
    note: 'Some of our graduates received this question in a real interview.',
  },
  {
    id: 'problem-find-peak-element',
    title: '162. Find Peak Element',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/find-peak-element/description/',
  },
  {
    id: 'problem-longest-consecutive-sequence',
    title: '128. Longest Consecutive Sequence',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/longest-consecutive-sequence/description/',
  },
  {
    id: 'problem-meeting-rooms-ii',
    title: '253. Meeting Rooms II',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/meeting-rooms-ii/description/',
  },
  {
    id: 'problem-product-of-array-except-self',
    title: '238. Product of Array Except Self',
    sourceGroup: 'Medium',
    requirement: 'Required',
    url: 'https://leetcode.com/problems/product-of-array-except-self/',
  },
  {
    id: 'problem-median-of-two-sorted-arrays',
    title: '4. Median of Two Sorted Arrays',
    sourceGroup: 'Hard',
    requirement: 'Optional',
    url: 'https://leetcode.com/problems/median-of-two-sorted-arrays/description/',
  },
  {
    id: 'problem-sliding-window-maximum',
    title: '239. Sliding Window Maximum',
    sourceGroup: 'Hard',
    requirement: 'Optional',
    url: 'https://leetcode.com/problems/sliding-window-maximum/description/',
  },
  {
    id: 'problem-trapping-rain-water-ii',
    title: '407. Trapping Rain Water II',
    sourceGroup: 'Hard',
    requirement: 'Optional',
    url: 'https://leetcode.com/problems/trapping-rain-water-ii/description/',
  },
];

export const arraysAndListsKnowledgeChecks: readonly KnowledgeCheck[] = [
  {
    id: 'quiz-array-access',
    question: 'What is the time complexity of accessing arr[k] in an array?',
    answer: 'O(1)',
  },
  {
    id: 'quiz-array-insert',
    question: 'What is the time complexity of inserting at index i in a dynamic array?',
    answer: 'O(N)',
  },
  {
    id: 'quiz-list-delete-first',
    question: 'What is the time complexity of deleting the first node in a linked list?',
    answer: 'O(1)',
  },
  {
    id: 'quiz-memory-efficiency',
    question: 'Which data structure is more memory efficient: an array or a linked list?',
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
  { id: 'what-is-a-list', label: 'Linked lists' },
  { id: 'arrays-vs-lists', label: 'Arrays vs. lists' },
  { id: 'common-interview-traps', label: 'Interview traps' },
] as const;

export const arraysAndListsOutroSections = [{ id: 'wrapping-up', label: 'Wrapping up' }] as const;

export const arraysAndListsExtraResources: readonly ExtraResource[] = [
  {
    title: 'LeetCode — Arrays 101',
    url: 'https://leetcode.com/explore/featured/card/fun-with-arrays/',
  },
  {
    title: 'LeetCode — Linked List',
    url: 'https://leetcode.com/explore/learn/card/linked-list/',
  },
  {
    title: 'Array Data Structure',
    url: 'https://www.geeksforgeeks.org/dsa/introduction-to-arrays-data-structure-and-algorithm-tutorials/',
  },
  {
    title: 'Linked List Structure',
    url: 'https://www.geeksforgeeks.org/dsa/linked-list-data-structure/',
  },
];
