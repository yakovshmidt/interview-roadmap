# Algorithms Content Plan

## Source of truth

The first Algorithms track is based on the author's Notion export provided on
2026-08-23. The export is source material, not runtime storage. Reviewed content is normalized
into Java classpath resources as described by
[ADR 0002](decisions/0002-resource-backed-curriculum.md). PostgreSQL stores track and topic
metadata, ordering, access grants, resource paths, and checksums.

The original export is preserved outside the application repository. We do not
commit the archive because it also contains drafts, private notes, unrelated
content, and binary assets.

## Source mapping

### Shared preparation material

The following pages inform the shared Start here section:

- `Who am I?` — author introduction, subject to editorial review.
- `[DRAFT] Coding` — source for coding interview format material.
- `Prep Roadmap` — editorial source for possible future pacing guidance.
- `How to Act as an Interviewer and Interviewee in Coding Mocks` — source for
  mock interview guidance.
- Interview experience pages — optional future editorial content, never exposed
  automatically.

### Algorithms foundations

- `How to Solve LeetCode Problems Effectively`
- `Time Complexity and Big O Notation`
- `Space Complexity`

### Data structures

- `Array and List`
- `Stack and Queue`
- `Map`
- `Heap (Priority Queue)`
- `Trees`
- `Graphs`
- `Tries (Prefix Trees)`

### Algorithmic techniques

- `Strings`
- `Backtracking`
- `Greedy`
- `[Optional] Dynamic Programming`

### Preserved pacing examples

The exported `Prep Roadmap` contains two example weeks:

- Week 1: two reading items, fifteen coding problems, mock guidance, one
  peer-to-peer mock, and a contest activity.
- Week 2: seventeen coding problems, one peer-to-peer mock, a contest activity,
  and an invited-speaker activity.

These examples remain authoring references. They are not runtime releases or learner assignments.

### Preserved for later tracks

The export also contains material for Java, CV/resume, system-design examples, and personal
interview experiences. Separate private behavioral-interview notes supplied on 2026-09-08 provide
only the neutral question headings for the planned Behavioral outline; answers, employment stories,
coaching feedback, and company notes remain outside the repository. All source material is kept out
of Algorithms. In
particular, the Java section already contains Garbage Collection and Concurrency
drafts with images, while the `Strings` Algorithms page is currently only a
placeholder and is not publishable yet.

## Content transformation

Every imported page goes through an explicit editorial step:

1. Preserve the author's meaning and examples.
2. Remove Notion navigation, private-property notices, draft labels, and
   internal-only instructions that are not intended for learners.
3. Replace Notion links with Interview Roadmap content links.
4. Keep third-party links, such as LeetCode resources, as external URLs.
5. Normalize headings, code blocks, callouts, tables, quizzes, and practice
   lists into supported Markdown.
6. Assign a stable topic key and stable item keys.
7. Classify each practice problem as `REQUIRED`, `RECOMMENDED`, or `OPTIONAL`.
8. Review the final page in desktop and mobile reading views before publication.

## Content model mapping

| Notion content | Interview Roadmap content |
| --- | --- |
| Page with explanatory material | Article |
| Practice-problem link | Coding problem |
| Quiz question and answer | Quiz question with answer options |
| Weekly roadmap | Future editorial reference |
| Mock or contest instruction | External activity |
| Extra material link | Article resource |

## Algorithms outline

```text
Algorithms
├── Foundations
│   ├── Solving LeetCode problems effectively
│   ├── Time complexity and Big O
│   └── Space complexity
├── Arrays, Strings and Hashing
│   ├── Arrays and lists
│   ├── Maps
│   ├── Strings (coming soon)
│   ├── Two pointers (coming soon)
│   ├── Sliding window (coming soon)
│   ├── Prefix sums (coming soon)
│   └── Binary search (coming soon)
├── Stacks, Queues and Heaps
│   ├── Stacks and queues
│   ├── Monotonic stack (coming soon)
│   ├── Monotonic queue (coming soon)
│   ├── Heaps and priority queues
│   └── Top K and two heaps (coming soon)
├── Recursion and Exhaustive Search
│   ├── Recursion fundamentals (coming soon)
│   ├── Divide and conquer (coming soon)
│   └── Backtracking
├── Sorting and Ordering
│   ├── Sorting fundamentals (coming soon)
│   ├── Merge sort (coming soon)
│   ├── Quick sort (coming soon)
│   ├── Heap sort (coming soon)
│   ├── Quickselect (coming soon)
│   └── Intervals (coming soon)
├── Trees and Tries
│   ├── Trees
│   ├── Depth-first traversal (coming soon)
│   ├── Breadth-first traversal (coming soon)
│   ├── Binary search trees (coming soon)
│   └── Tries
├── Graphs
│   ├── Graphs
│   ├── Graph traversal (coming soon)
│   ├── Topological sorting (coming soon)
│   ├── Union-Find (coming soon)
│   └── Shortest paths (coming soon)
├── Optimization Techniques
│   ├── Greedy algorithms
│   ├── Dynamic programming (optional)
│   └── Multidimensional dynamic programming (coming soon)
└── Interview Practice
    └── Coding mock guidance
```

This runtime outline shows the complete planned learning path. Reviewed lessons are active and
readable. Lessons without reviewed content are visible as disabled `Coming soon` leaves; they do not
offer a reader link or progress control. A planned lesson becomes `ACTIVE` only after its article and
supporting resources complete editorial review.

## Known content gaps

The source already references several important patterns through practice
problems, but it does not yet provide a dedicated article for each of them.
The ordered authoring backlog follows the target learning path and includes:

- Two pointers
- Sliding window
- Prefix sums
- Binary search
- Recursion
- Divide and conquer
- Sorting and intervals
- Monotonic stack and queue
- Union-Find
- Topological sorting
- Shortest paths

These gaps do not block the first release. They remain visible as disabled roadmap items and can be
authored one at a time.

## Editorial review queue

The export is the author's source, but publication still requires technical and
product review. The first pass must:

- verify every complexity table and example;
- clarify that ordered-array deletion at the head is `O(N)`;
- clarify that linked-list insertion is `O(1)` only when the relevant node is
  already known;
- standardize examples on the language selected for each lesson;
- replace self-referencing Notion links with stable application links;
- remove private-property notices and internal draft instructions;
- keep quiz correctness and explanations out of learner API responses until
  submission;
- keep practice problems outside article Markdown so they remain structured and independently
  checkable.

## Publication policy

- Only reviewed classpath content is linked by a topic.
- A track grant exposes every active topic and disabled coming-soon topic metadata in that track.
- Updating a topic resource updates it for every learner with that track after deployment.
- Git review and history provide editorial audit and rollback.
- There is no runtime publication, content-version, or release-assignment workflow in the MVP.
