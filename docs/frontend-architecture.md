# Frontend Architecture

## Responsibilities

The frontend renders state owned by the Java API and handles navigation, forms, transient feedback,
and accessibility. It does not decide whether an account or track is accessible. Production
content comes from protected backend endpoints; frontend fixtures are limited to development and
tests.

## Stack

- React and TypeScript
- Vite
- React Router
- TanStack Query for server state
- A thin native-fetch API layer
- `react-markdown` with GFM and no raw HTML
- Vitest and React Testing Library
- Playwright and automated accessibility checks for critical journeys when introduced

Redux and Zustand are unnecessary. URL state identifies a track and topic, TanStack Query owns
remote state, and component state handles only transient interface behavior.

## Routes

```text
/                                      Public Blueprint landing
/login                                Credential registration/login and social login options
/roadmap                              Granted-track preparation-path overview
/roadmap/:trackKey                    Granted track roadmap
/learn/:trackKey/topics/:topicKey    Protected topic reader
/admin/users                           Account tabs, track controls, and roadmap editor
/*                                     Not found
```

Current prototype `/algorithms/:topicKey` routes may remain until the protected learner endpoints
replace them in one tested slice.

## Feature ownership

```text
frontend/src
├── app/                               router, providers, query client
├── pages/                             route-level composition
├── features/
│   ├── auth/
│   ├── catalog/                       granted tracks and topics
│   ├── content/                       topic resource rendering
│   ├── progress/                      prototype local completion
│   └── admin/                         user discovery, track grants, and roadmap editing
├── components/                        current small shared UI set
└── test/
```

Do not add a new abstraction or state store until a concrete second consumer requires it.

The login page keeps local sign-in and registration in one focused card. Google is the only active
social provider; GitHub, Apple, and LinkedIn remain disabled and explicitly labeled `Coming soon`.
Registration shows neutral, matching, or mismatching password-confirmation states and submits both
fields for independent backend validation. Passwords are submitted only to the same-origin backend
and are never stored in browser state after navigation.

## Query keys

```text
['session']
['tracks', 'mine']
['roadmap-graph', userId]
['track', trackKey]
['topic', trackKey, topicKey]
['progress-summary', userId]
['admin', 'users']
['admin', 'users', userId, 'track-grants']
['admin', 'users', userId, 'roadmap']
```

## Learner overview

```text
Header
Preparation path
  Algorithms → System Design
                  ├── Behavioral ─┐
                  └── CV ─────────┴→ Job Search
```

Only granted tracks are rendered for a learner; administrators see every active track. Each node
links to `/roadmap/:trackKey`. The frontend derives visual levels from the authenticated learner's
backend DAG instead of a hardcoded track list. Compact `After …` labels preserve exact dependencies
when a level contains several branches. The graph describes preparation order but does not enforce
prerequisites or change access. A granted node without edges remains independently available.

The administrator page separates entitlement from guidance. Grant and revoke actions decide which
tracks a learner can open. The roadmap editor then displays only those granted tracks and replaces
their directed edges through the administrator API. Selecting a source output and a destination
input means that the destination follows the source. Administrators can freely position cards,
apply a topological auto-layout, fit the canvas to its viewport, and undo or redo up to 50 draft
changes before saving. Canvas coordinates are persisted with the graph. Closing the editor or
leaving the page warns before discarding unsaved work. The client prevents obvious invalid edges
for immediate feedback, while the backend remains authoritative for access, duplicate, self-edge,
and cycle validation.

The overview renders an accessible overall progress bar from the protected progress-summary API.
It counts completed published material topics across accessible tracks and excludes sections and
coming-soon topics. Each track card renders the same server-owned counts and state. The primary
continuation link prefers an in-progress topic, then the first not-started topic in personalized
path and curriculum order. A progress failure has an inline retry and does not block track
navigation.

## Track roadmap

```text
Header
Back to your roadmap
Selected track
  Algorithms
    Foundations
      Ordered foundation materials
    Arrays, Strings and Hashing
      Ordered active and coming-soon materials
    Stacks, Queues and Heaps
      Ordered active and coming-soon materials
    Recursion and Exhaustive Search
      Ordered active and coming-soon materials
    Sorting and Ordering
      Ordered coming-soon materials
    Trees and Tries
      Ordered active and coming-soon materials
    Graphs
      Ordered active and coming-soon materials
    Optimization Techniques
      Ordered active and coming-soon materials
    Interview Practice
      Ordered active materials
  Java Backend
    Ordered active topic tree
  System Design
    Ten ordered sections
      Disabled coming-soon materials
  Behavioral
    Foundations
      Disabled coming-soon preparation materials
    Non-STAR
      Disabled coming-soon question materials
    STAR
      Disabled coming-soon question materials
  CV
    CV Foundations
      Disabled coming-soon CV materials
  Job Search
    Empty placeholder for future content
```

An active learner with no grants sees a clear empty state. Ungranted tracks and hidden topic
metadata are not inferred from the public catalogue.

The track page answers one question: "What should I study in this track?"
It also shows the selected track's completed and total published-topic counts from the same summary
response. The frontend derives the rounded display percentage from those server-owned counts.
Curriculum sections at every depth are native disclosure controls: the first unfinished top-level
section opens automatically, nested sections inside an open ancestor start expanded, and the other
section summaries remain visible with active, completed, and coming-soon counts. Learners can
expand any section without losing the curriculum order.

```text
Algorithms
Short explanation

1. Foundations
   1. How to Solve LeetCode Problems Effectively
   2. Time Complexity and Big O
   3. Space Complexity
2. Arrays, Strings and Hashing
   1. Arrays and Lists
   2. Maps
   3. Strings (coming soon)
   4. Two Pointers (coming soon)
   5. Sliding Window (coming soon)
   6. Prefix Sums (coming soon)
   7. Binary Search (coming soon)
3. Stacks, Queues and Heaps
   1. Stack and Queue
   2. Monotonic Stack (coming soon)
   3. Monotonic Queue (coming soon)
   4. Heap and Priority Queue
   5. Top K and Two Heaps (coming soon)
...
9. Interview Practice
   1. Coding Mocks
```

The backend supplies the hierarchy and sibling order. There are no weekly, scheduled, or
learner-specific sequences. `COMING_SOON` materials appear in the tree as disabled items without a
reader link or completion control. `ARCHIVED` topics remain hidden.

## Topic reader

```text
Header

Track outline       Topic body                    On this page
                    Title
                    Markdown article
                    Practice problems
                    Quiz, when present
                    Extra resources
                    Previous / Next
```

At medium widths the right table of contents disappears. On mobile the track outline becomes a
compact menu and the table of contents becomes a native `<details>` element. Tables scroll
horizontally instead of shrinking text.

## Prototype completion

The existing native checkboxes and local browser progress remain under ADR 0001. The UI must label
article reading, problem solving, and optional quiz work accurately. This state is not sent as an
access decision and does not unlock content.

## Accessibility and responsive requirements

- Semantic HTML and visible keyboard focus.
- Status is never represented by color alone.
- Route navigation moves focus to the page `<h1>`.
- Mobile menus close with Escape and return focus to their trigger.
- Interactive targets are at least 44 by 44 CSS pixels where practical.
- Mutating errors are inline, not toast-only.
- Verify 360, 768, 1024, and 1440 pixel widths for substantial UI changes.

## Testing

### Unit and integration

- Visitor, signed-in-without-grant, learner-with-grant, and administrator states
- Granted-track filtering and topic order
- Direct unavailable-topic navigation
- Admin grant success, repeated action, error, and CSRF behavior
- Admin roadmap loading, connection, cycle prevention, replacement, and conflict behavior
- Reader loading, empty, and error states

### End to end

1. A new Google user returns to the public landing as an active basic account.
2. An administrator grants Algorithms.
3. `Preparation Track` appears and the learner sees Algorithms, its active topics, and disabled
   coming-soon topics.
4. An ungranted track or topic cannot be loaded directly.
5. An administrator can preview every active track.
6. Prototype completion survives a browser reload.
