# Frontend Architecture

## Responsibilities

The frontend presents the state owned by the Java API. It handles navigation,
rendering, forms, optimistic feedback, and accessibility. It does not decide
whether a learner may access a track, whether a release is available, or how
progress is calculated.

Production content belongs to the backend. Frontend fixtures are short and exist
only for development and tests.

## Stack

- React and TypeScript
- Vite
- React Router in data-router mode
- TanStack Query for server state
- A generated OpenAPI type layer and a thin native-fetch client
- Tailwind CSS with project-owned design tokens
- `react-markdown` and GFM support for trusted Markdown without raw HTML
- Vitest, React Testing Library, and MSW
- Playwright and automated accessibility checks for critical journeys

Redux and Zustand are not required for the MVP. URL state identifies the track,
release, and content item. TanStack Query owns remote state. React state is
limited to transient interface state such as a mobile drawer or unsent quiz
answers.

## Routes

```text
/                                      Public landing
/login                                Login method selection
/auth/complete                         OAuth completion state
/pending                               Waiting for approval
/learn                                 Shared Start here + track choice
/learn/:trackKey                      One track roadmap
/learn/:trackKey/content/:contentKey Article, task, or quiz reader
/learn/:trackKey/releases/:releaseId  Assigned week or month

/admin/users                           Pending registrations
/admin/users/:userId                   User access and release assignment
/admin/releases                        Release templates
/forbidden                             Explicit access error
/*                                     Not found
```

The learning hub remains a stable home. A separate Continue action points to the
last active item instead of automatically redirecting the learner away from the
hub.

## Source structure

```text
frontend/
├── src/
│   ├── app/
│   │   ├── router.tsx
│   │   ├── providers.tsx
│   │   └── query-client.ts
│   ├── pages/
│   │   ├── landing/
│   │   ├── pending/
│   │   ├── learning-hub/
│   │   ├── track-roadmap/
│   │   ├── content-reader/
│   │   ├── release/
│   │   ├── admin-users/
│   │   ├── admin-user/
│   │   └── admin-releases/
│   ├── features/
│   │   ├── auth/
│   │   ├── track-access/
│   │   ├── roadmap/
│   │   ├── content/
│   │   ├── progress/
│   │   ├── quiz/
│   │   └── admin/
│   ├── shared/
│   │   ├── api/
│   │   │   ├── client.ts
│   │   │   ├── errors.ts
│   │   │   └── generated/
│   │   ├── layout/
│   │   ├── ui/
│   │   ├── lib/
│   │   └── styles/
│   │       ├── tokens.css
│   │       ├── global.css
│   │       └── prose.css
│   └── test/
└── e2e/
```

Route-level `pages` compose screens. Business interaction belongs in
`features`. Reusable technical pieces belong in `shared`. We do not create one
unbounded global `components` directory.

## Query keys

```text
['session']
['learning-hub']
['track', trackKey, 'roadmap']
['content', trackKey, contentKey]
['release', releaseId]
['admin', 'users', status]
['admin', 'user', userId]
['admin', 'releases']
```

The frontend uses explicit states rather than conflicting booleans:

```text
TrackAccess:     GRANTED | NOT_GRANTED | COMING_SOON
Availability:    AVAILABLE | LOCKED
ContentKind:     ARTICLE | PROBLEM | QUIZ | EXTERNAL_ACTIVITY
Requirement:     REQUIRED | RECOMMENDED | OPTIONAL
ProgressStatus:  NOT_STARTED | IN_PROGRESS | COMPLETED
```

## Learning hub

```text
Header
Introduction + Continue
Start here
  Introduction
  Interview formats
  How to prepare
  Timelines
  Motivation
Choose a track
  Algorithms                 Continue →
  Java Backend               Coming soon
  System Design              Coming soon
  Behavioral                 Coming soon
  Object-Oriented Design     Coming soon
  CV                         Coming soon
```

Future, unpaid, and not-yet-released content use different wording. They must
not be represented by one ambiguous lock state.

## Algorithms roadmap

The roadmap answers "where am I in Algorithms?" Weekly releases answer "what
should I do now?" They remain separate interface concepts.

```text
Algorithms
Short explanation + progress

Current release
Week 1 · Arrays and Lists
5 of 9 REQUIRED items complete
[Continue]

Roadmap
1. Interview foundations
2. Core data structures
3. Algorithmic techniques
4. Guided practice
```

The roadmap may show future module names, but it never exposes hidden task
titles or the size of unreleased paid content.

## Content reader

The desktop reader uses a narrow article column and track navigation:

```text
Header

Track outline       Article, approximately 68–72ch       On this page
                    Title and metadata
                    Markdown content
                    Code and tables
                    Knowledge check
                    Assigned practice
                    Completion control
                    Previous / Next
```

At medium widths the right table of contents disappears. On mobile the track
outline becomes a drawer and the table of contents becomes a native `<details>`
element near the top. Tables scroll horizontally rather than shrinking text.

## Arrays and Lists example

The author-provided page is decomposed into separate entities:

```text
Article body
├── Arrays
├── Fixed and dynamic arrays
├── Multidimensional arrays
├── Linked lists
├── Comparison table
└── Common interview traps

Quiz
├── Four structured questions
└── Answers hidden until submission

Problem library
├── REQUIRED problems assigned in the current release
├── RECOMMENDED problems selected by the administrator
└── Unassigned problems hidden from the learner

Extra resources
└── Clearly marked external links
```

The original embedded practice list must not remain inside article Markdown,
otherwise learners can see problems that the administrator has not released.

Completing an article means "read"; completing a problem means "solved"; quiz
completion follows the configured submitted/passed policy. The interface uses
the correct verb for each kind.

## Completion behavior

1. The learner changes a native labelled checkbox.
2. The feature updates the TanStack Query cache optimistically and temporarily
   disables that checkbox.
3. It sends the desired completion state with an idempotent `PUT` request.
4. The backend returns the authoritative item, release, and track progress.
5. The feature confirms or rolls back the optimistic state.
6. An inline error remains next to the item when retry is required.
7. An `aria-live` region announces the saved state.

Mutations for one item are serialized so rapid clicks cannot arrive out of
order. The interface never recalculates REQUIRED/RECOMMENDED/OPTIONAL progress rules.

## Accessibility and responsive requirements

- Semantic HTML; no clickable `div` elements.
- Visible keyboard focus.
- Status is never represented by color alone.
- Route navigation moves focus to the page `<h1>`.
- Drawers trap focus, close with Escape, and return focus to their trigger.
- Interactive targets are at least 44 by 44 CSS pixels where practical.
- External destinations are visibly identified.
- Mutating errors are inline, not toast-only.
- Desktop widths: 1024 and 1440 px.
- Responsive checks: 360 and 768 px.
- Automated checks are complemented by manual keyboard testing.

## Frontend testing

### Unit and integration

- Route guards and account states
- Track access states
- Roadmap and release rendering
- Optimistic completion success and rollback
- Quiz answer and result behavior
- Error and empty states

Tests use Vitest, React Testing Library, and MSW and assert behavior visible to a
learner rather than component internals.

### End to end

1. Pending learner cannot open `/learn`.
2. Approved learner opens Algorithms.
3. Unavailable content cannot be loaded by URL.
4. Completion survives a reload.
5. Administrator approves a user and assigns a release.
6. Main journeys pass automated accessibility checks.
