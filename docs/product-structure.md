# Product Structure

## Product decision

Interview Roadmap uses a minimal hub-and-track structure.

The learning hub keeps the shared introduction and the track selector on one
page. Selecting a track opens its own focused roadmap page. Long articles,
quizzes, and task details open in a dedicated reading view because placing all
content for every track on one document would become difficult to navigate and
expensive to load.

This gives us the simplicity of Interviews.school without copying its single
flat curriculum.

## Information architecture

```text
Public landing
└── Google sign-in
    ├── Pending approval
    └── Learning hub
        ├── Start here (shared content)
        └── Track selector
            ├── Algorithms roadmap
            ├── Java Backend roadmap
            ├── System Design roadmap
            ├── Behavioral Interviews roadmap
            ├── Object-Oriented Design roadmap
            └── CV roadmap

Selected track roadmap
├── Modules
├── Articles
├── Tasks
└── Quizzes
```

Only Algorithms is active in the first release. Other tracks remain visible as
disabled placeholders so the direction of the product is clear without adding
unfinished screens.

## Main user states

### Visitor

- Sees the product explanation.
- Can sign in with Google.
- Cannot see paid content.

### Pending user

- Sees that the access request was received.
- Cannot access shared or track content yet.
- Receives access after manual administrator approval.

### Approved user

- Can read the shared Start here section.
- Can select tracks granted by the administrator.
- Sees only content releases assigned to them.
- Can mark articles and tasks complete and submit quizzes.

### Administrator

- Reviews pending users.
- Grants access to one or more tracks.
- Assigns an ordered release to a user.
- Can inspect basic completion progress.

## Learning hub

The hub has three vertical sections and deliberately avoids a traditional
dashboard full of cards and statistics.

### 1. Introduction

- Product promise and a short explanation.
- One thin overall progress indicator.
- A single Continue action when progress already exists.

### 2. Start here

Content shared by all interview tracks:

1. Introduction and how weekly releases work.
2. Interview formats and the interview loop.
3. How to prepare and communicate effectively.
4. Preparation timelines for 3, 6, and 12 months.
5. Motivation and sustainable practice.

### 3. Choose a track

Tracks appear as a small selector. Selecting an available track navigates to its
own ordered roadmap. Locked and future tracks display only a short status and
never reveal paid content.

## Reading view

Long-form content opens in a distraction-free page:

```text
Header: Interview Roadmap / Algorithms / Arrays and Lists

Track outline       Article body
                    Headings
                    Examples
                    External resources
                    Quiz or action items
                    [Mark complete]

                    Previous              Next
```

On mobile, the track outline becomes a compact menu. The article remains the
dominant part of the page.

## Algorithms track

The first track is based on the author's Notion export.

### Module 1: Interview foundations

- How to Solve LeetCode Problems Effectively
- Time Complexity and Big O Notation
- Space Complexity
- How to Act as an Interviewer and Interviewee in Coding Mocks

### Module 2: Core data structures

- Arrays and Lists
- Maps
- Stacks and Queues
- Heaps and Priority Queues
- Trees
- Graphs
- Tries

### Module 3: Algorithmic techniques

- Strings
- Backtracking
- Greedy Algorithms
- Dynamic Programming (optional)

### Module 4: Guided practice

- Manually curated weekly releases
- Required, recommended, and optional problems
- Peer-to-peer mock activities
- Contest participation
- Review and revisit tasks

The initial Notion roadmap contains two ready-made weeks. All additional
practice problems remain in the content library until the administrator places
them in a release.

## Release rules

1. Track access and content availability are separate permissions.
2. Granting Algorithms access exposes the shared introduction and Algorithms
   shell, but not every task in the library.
3. A release contains an ordered list of articles, tasks, quizzes, and external
   activities.
4. A release can be assigned immediately or scheduled for a date.
5. Progress is calculated only from released required items.
6. Recommended and optional items do not prevent completion.
7. Published releases are immutable; a correction creates a new version so
   existing progress remains stable.

## Proposed routes

```text
/                              Public landing
/pending                       Waiting for administrator approval
/learn                         Shared introduction and track selection
/learn/:trackSlug              Focused roadmap for one track
/learn/:trackSlug/content/:contentSlug
                               Reading, task, or quiz view
/learn/:trackSlug/releases/:releaseId
                               One assigned week or month
/admin/requests                Pending registrations
/admin/users/:userId           User access and assigned releases
/admin/releases                Release management
```

## Frontend building blocks

```text
AppShell
├── Header
├── LearningHub
│   ├── OverallProgress
│   ├── SharedContentList
│   └── TrackSelector
├── TrackRoadmap
│   ├── CurrentRelease
│   └── ModuleList
├── ContentReader
│   ├── TrackNavigation
│   ├── ArticleRenderer
│   ├── TaskChecklist
│   ├── Quiz
│   └── PreviousNextNavigation
└── AdminShell
    ├── AccessRequestTable
    ├── UserAccessEditor
    └── ReleaseEditor
```

## Visual direction

- Warm neutral page background and white reading surfaces.
- One restrained accent color.
- Strong typography and generous spacing.
- Thin separators instead of heavy cards and shadows.
- Compact track cards only where a real choice is required.
- Progress shown as a percentage and a thin bar.
- No gamification, badges, streaks, or invented metrics in the MVP.
- Desktop and mobile use the same content order.

## Delivery order

1. Build the learning hub with static sample content.
2. Build the article reading view and responsive track navigation.
3. Create the Spring Boot application and PostgreSQL schema.
4. Add Google sign-in, pending approval, and track access.
5. Import the Algorithms content library.
6. Add manual releases and completion progress.
7. Add quizzes and administrator email notifications.
8. Deploy the MVP through Docker Compose.
