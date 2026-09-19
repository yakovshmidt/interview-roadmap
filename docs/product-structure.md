# Product Structure

## Product decision

Blueprint combines a public career-community landing with a private interview-preparation
roadmap. Google or local credential registration creates an account; it does not represent
community acceptance or learning access. A learner sees `Preparation Track` after an administrator
grants at least one track.

This keeps the simplicity of Interviews.school without copying its single flat curriculum.

## Information architecture

```text
Public Blueprint landing
├── Community introduction
├── Community groups and FAQ
├── Join the Community (external Google Form)
└── Login
    ├── Username or email + password
    ├── Create account
    ├── Google
    └── GitHub, Apple, LinkedIn (coming soon)

Preparation Track (visible with at least one track grant)
├── Granted-track overview
│   └── A per-user backend-configured DAG of granted tracks
└── Separate granted-track pages
    ├── Algorithms
    │   ├── Section (optional, recursively nested)
    │   │   └── Topic
    │   │   ├── Article
    │   │   ├── Practice problems
    │   │   ├── Extra resources
    │   │   └── Quiz (optional)
    │   └── Next topic
    ├── Java Backend
    ├── System Design
    ├── Behavioral
    ├── Object-Oriented Design
    ├── CV
    └── Job Search
```

Only Algorithms has readable curriculum content now. System Design, Behavioral, and CV expose
their planned outlines as `Coming soon`; Job Search is an empty placeholder. Other tracks remain
unavailable until their first reviewed topic or approved outline exists.

## Main user states

### Visitor

- Sees the product explanation and login action.
- Cannot read protected curriculum content.

### Signed-in user without grants

- Sees the same public landing and account controls.
- Does not see `Preparation Track` or protected curriculum content.

### Learner with a track grant

- Sees only tracks granted by an administrator.
- Immediately sees all active topics and disabled coming-soon topics in each granted track.
- Reads the current topic content and uses its problems, resources, and optional quiz.
- Keeps completion state in their Blueprint account.

### Administrator

- Sees every active track, its readable topics, and its coming-soon outline without requiring grants
  for their own account.
- Opens `Preparation Track` to preview the learner experience.
- Reviews learners and administrators in separate account tabs.
- Grants or revokes complete tracks.
- Includes or removes tracks from their own personal roadmap without losing administrative access
  to the underlying materials.
- Cannot change another administrator's personal roadmap.
- Connects a learner's granted tracks into an acyclic preparation path; tracks without a connecting
  edge begin in parallel.
- Applies administrator-managed roadmap templates that replace a user's included tracks and graph
  in one atomic operation. The initial `FAANG preparation` template remains editable through the
  template API rather than being hardcoded in the browser.
- Does not assemble weekly releases or learner-specific topic sequences.

## Public landing and learner roadmap

The public home remains a restrained Blueprint community landing. It explains who the community is
for, summarizes its professional groups and activities, answers common questions, and links directly
to the external application form. Login remains available in the header. `/roadmap` contains:

1. Overall progress across granted tracks.
2. A direct continuation link to an in-progress topic, or the first incomplete topic in path order.
3. A graph of granted tracks in the recommended path.
4. Per-track progress and a link from each graph node to that track's hierarchical roadmap.

A user without grants does not see the roadmap navigation. Direct access shows a clear empty state.
The graph is advisory: it does not create prerequisites or automatic unlocking.

The overview shows overall progress across published material topics in every accessible track.
Each separate track page shows the same calculation for that track. Every published material topic
has equal weight; sections, `Coming soon` topics, archived topics, and ungranted tracks are excluded.
Progress is derived from PostgreSQL checkpoint completion rather than stored as a percentage.
The page keeps long curricula compact by expanding the first unfinished top-level section and
collapsing the remaining sections into progress-labelled rows that learners can open on demand.

## Topic reader

```text
Header: Interview Roadmap / Algorithms / Arrays and Lists

Track outline       Topic body
                    Table of contents
                    Article
                    Practice problems
                    Quiz, when present
                    Extra resources

                    Previous              Next
```

On mobile, the outline becomes a compact menu. The topic body remains dominant.

## Algorithms order

### Foundations

- How to Solve LeetCode Problems Effectively
- Time Complexity and Big O Notation
- Space Complexity

### Arrays, Strings and Hashing

- Arrays and linked lists
- Hash maps and sets
- Strings
- Two pointers
- Sliding window
- Prefix sums
- Binary search

### Stacks, Queues and Heaps

- Stack, queue, and deque
- Monotonic stack
- Monotonic queue
- Heap and priority queue
- Top K and two heaps

### Recursion and Exhaustive Search

- Recursion fundamentals
- Divide and conquer
- Backtracking

### Sorting and Ordering

- Sorting fundamentals
- Merge sort
- Quick sort
- Heap sort
- Quickselect
- Intervals

### Trees and Tries

- Tree fundamentals
- Depth-first traversal
- Breadth-first traversal
- Binary search trees
- Tries

### Graphs

- Graph representation
- Graph DFS and BFS
- Topological sorting
- Union Find
- Shortest paths

### Optimization Techniques

- Greedy algorithms
- One-dimensional dynamic programming
- Multidimensional dynamic programming

### Interview Practice

- Coding mocks

The roadmap shows reviewed materials as readable checklist items and uncovered topics as disabled
`Coming soon` leaves. Coming-soon leaves have no reader link or completion control. Within each
branch, an advanced pattern immediately follows the foundation it extends.

## System Design order

System Design follows ten dependency-ordered sections: Design Foundations, From Client to Server,
Data Storage, Scaling Data, Caching and Content Delivery, Asynchronous Processing, Distributed
System Patterns, Reliability and Resilience, Observability and Security, and Design Exercises. The
complete topic outline and authoring rules live in `system-design-content-plan.md`.

All System Design materials initially appear as disabled `Coming soon` leaves. The track is active
so administrators can preview its complete outline and grant it to a learner; no topic opens until
its reviewed resource bundle is promoted to `ACTIVE`.

## Behavioral order

Behavioral starts with interview and STAR foundations, then separates direct `Non-STAR` questions
from story-based `STAR` questions. The complete privacy-safe outline and authoring rules live in
`behavioral-content-plan.md`.

All Behavioral materials initially appear as disabled `Coming soon` leaves. The track is active so
administrators can preview and grant the outline, but no private source answer is stored in the
repository or returned by an API.

## CV order

CV contains one initial `CV Foundations` section covering purpose, structure, professional
summaries, experience and impact, skills and keywords, role-specific tailoring, and final review.
The complete outline and authoring rules live in `cv-content-plan.md`.

All CV materials initially appear as disabled `Coming soon` leaves. A user's roadmap graph may put
CV in parallel with Behavioral or in any other acyclic order. This relationship is guidance only
and does not change track grants.

## Job Search placeholder

Job Search is an intentionally empty track placeholder. Its curriculum will be defined later rather
than inferred prematurely. The default graph converges Behavioral and CV into it, but each user's
graph can be replaced independently. Edges do not create prerequisites or automatic unlocking.

## Access rules

1. Google or local credential registration creates an active basic account without curriculum
   access.
2. An active track grant exposes every active topic plus disabled coming-soon metadata in that track.
3. Topic content is not separately assigned, scheduled, or versioned.
4. A content update becomes current for every learner with the track.
5. Topic order inside a track is global. Track sequence and parallel branches are personalized as a
   backend DAG with persisted track positions. Start and End are non-track terminals that may fan
   out or converge; cycles and graphs that leave a track outside the Start-to-End flow are rejected.
6. Direct URLs enforce the same backend grant check as the learner home.
7. Administrators may access every active track, its readable topics, and its coming-soon outline
   without grants. Explicitly removed tracks are hidden only from that administrator's personal
   roadmap and may be added again without changing their administrative content access.
8. Roadmap templates are administrator-only database records. Applying one replaces both the
   personal track selection and graph, and never weakens normal track authorization.

## Current routes

```text
/                              Public Blueprint landing
/login                         Login method selection
/roadmap                       Overview of granted tracks, or every track for an administrator
/roadmap/:trackKey             Hierarchical roadmap for one granted track
/learn/:trackKey/topics/:topicKey   Protected topic reader
/admin/users                   Learners and administrators, track controls, and roadmap graphs
```

Section topics organize the roadmap and are not directly readable. Material topics open through
the protected learner route.

## Visual direction

- White or warm-neutral surfaces and one restrained accent color.
- Strong typography, generous spacing, and thin separators.
- Progress shown simply; no gamification, badges, streaks, or invented metrics.
- Tracks and section topics form non-interactive hierarchy nodes; only material topics have
  completion checkboxes.
- Desktop and mobile preserve the same content order.

## Delivery order

1. Separate the public Blueprint landing from `Preparation Track`.
2. Register Google users as active basic accounts.
3. Use track grants as the only learner curriculum entitlement.
4. Let administrators preview all active tracks.
5. Simplify the administrator page to registered users and track grants.
6. Organize Algorithms foundations and materials as a topic tree.
7. Add future tracks one reviewed topic at a time.
