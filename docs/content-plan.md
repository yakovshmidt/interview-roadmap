# Algorithms Content Plan

## Source of truth

The first Algorithms track is based on the author's Notion export provided on
2026-08-23. The export is source material, not runtime storage. During the backend
transition, reviewed content is normalized into versioned Java classpath resources
as described by [ADR 0002](decisions/0002-resource-backed-curriculum.md). A later
PostgreSQL catalogue will control access, ordering, releases, and progress.

The original export is preserved outside the application repository. We do not
commit the archive because it also contains drafts, private notes, unrelated
content, and binary assets.

## Source mapping

### Shared preparation material

The following pages inform the shared Start here section:

- `Who am I?` — author introduction, subject to editorial review.
- `[DRAFT] Coding` — source for coding interview format material.
- `Prep Roadmap` — source for pacing and initial releases.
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

### Ready-made releases

The exported `Prep Roadmap` contains two initial weeks:

- Week 1: two reading items, fifteen coding problems, mock guidance, one
  peer-to-peer mock, and a contest activity.
- Week 2: seventeen coding problems, one peer-to-peer mock, a contest activity,
  and an invited-speaker activity.

These weeks are imported as draft release templates. They are not assigned to a
user automatically.

### Preserved for later tracks

The export also contains material for Java, behavioral interviews, CV/resume,
system-design examples, and personal interview experiences. It remains source
material for later tracks and is not silently mixed into Algorithms. In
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
6. Assign a stable slug and content version.
7. Classify each practice problem as `REQUIRED`, `RECOMMENDED`, or `OPTIONAL`.
8. Review the final page in desktop and mobile reading views before publication.

## Content model mapping

| Notion content | Interview Roadmap content |
| --- | --- |
| Page with explanatory material | Article |
| Practice-problem link | Coding problem |
| Quiz question and answer | Quiz question with answer options |
| Weekly roadmap | Draft release template |
| Mock or contest instruction | External activity |
| Extra material link | Article resource |

## Algorithms outline

```text
Algorithms
├── Interview foundations
│   ├── Solving LeetCode problems effectively
│   ├── Time complexity and Big O
│   ├── Space complexity
│   └── Coding mock guidance
├── Core data structures
│   ├── Arrays and lists
│   ├── Maps
│   ├── Stacks and queues
│   ├── Heaps and priority queues
│   ├── Trees
│   ├── Graphs
│   └── Tries
├── Algorithmic techniques
│   ├── Strings
│   ├── Backtracking
│   ├── Greedy algorithms
│   └── Dynamic programming (optional)
└── Guided practice
    ├── Weekly releases
    ├── Revisit tasks
    ├── Coding mocks
    └── Contest activities
```

## Known content gaps

The source already references several important patterns through practice
problems, but it does not yet provide a dedicated article for each of them.
Potential future lessons include:

- Two pointers
- Sliding window
- Binary search
- Sorting and intervals
- Recursion
- Union-Find
- Topological sorting
- Shortest paths

These gaps do not block the first release. They remain explicit backlog items
and can be authored one at a time.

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
- move practice problems out of article Markdown so unreleased tasks stay
  hidden.

## Publication policy

- Imported content starts as `DRAFT`.
- Only an administrator can publish a content version.
- Publishing content does not make it visible to every learner.
- Track access and release assignment are separate controls.
- Published release contents are immutable; corrections create a new version.
- Learner progress always references the exact content version that was
  assigned.
