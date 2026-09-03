# Product Structure

## Product decision

Interview Roadmap uses a minimal hub-and-track structure. After approval, a learner sees only the
tracks granted by an administrator. Opening a track shows all of its active topics in one global
order. Long articles and topic exercises open in a focused reader.

This keeps the simplicity of Interviews.school without copying its single flat curriculum.

## Information architecture

```text
Public landing
└── Login
    ├── Google
    └── Email and password (coming soon)
        ↓
Pending approval
        ↓
Learner home
├── Shared introduction
└── Granted tracks
    ├── Algorithms
    │   ├── Topic
    │   │   ├── Article
    │   │   ├── Practice problems
    │   │   ├── Extra resources
    │   │   └── Quiz (optional)
    │   └── Next topic
    ├── Java Backend
    ├── System Design
    ├── Behavioral Interviews
    ├── Object-Oriented Design
    └── CV
```

Only Algorithms has curriculum content now. Other tracks can remain unavailable until their first
reviewed topic exists.

## Main user states

### Visitor

- Sees the product explanation and login action.
- Cannot read protected curriculum content.

### Pending user

- Sees that the account is waiting for approval.
- Cannot read protected curriculum content.

### Active learner

- Sees only tracks granted by an administrator.
- Immediately sees all active topics in each granted track.
- Reads the current topic content and uses its problems, resources, and optional quiz.
- Keeps prototype completion state in the current browser.

### Administrator

- Reviews pending users.
- Approves or rejects an account.
- Grants or revokes complete tracks.
- Does not assemble weekly releases or learner-specific topic sequences.

## Learner home

The home remains a restrained single-column page:

1. Short introduction and progress summary.
2. Shared preparation content when available.
3. Granted tracks in global `position` order.
4. Topics within each track in global `position` order.

An active learner with no grants sees a clear empty state instead of catalogue details.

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

### Interview foundations

- How to Solve LeetCode Problems Effectively
- Time Complexity and Big O Notation
- Space Complexity
- How to Act as an Interviewer and Interviewee in Coding Mocks

### Core data structures

- Arrays and Lists
- Maps
- Stacks and Queues
- Heaps and Priority Queues
- Trees
- Graphs
- Tries

### Algorithmic techniques

- Strings
- Backtracking
- Greedy Algorithms
- Dynamic Programming (optional)

## Access rules

1. Approval and track access are separate administrator actions.
2. An active track grant exposes every active topic in that track.
3. Topic content is not separately assigned, scheduled, or versioned.
4. A content update becomes current for every learner with the track.
5. Topic and track order are global, not individualized.
6. Direct URLs enforce the same backend grant check as the learner home.

## Current routes

```text
/                              Public or learner home
/login                         Login method selection
/pending                       Waiting for administrator approval
/algorithms/:topicKey          Current prototype topic reader
/admin/users                   User approval and track grants
```

The topic route will move to `/learn/:trackKey/topics/:topicKey` when the learner API replaces the
prototype reader. That routing change is not part of the data-model simplification.

## Visual direction

- White or warm-neutral surfaces and one restrained accent color.
- Strong typography, generous spacing, and thin separators.
- Progress shown simply; no gamification, badges, streaks, or invented metrics.
- Desktop and mobile preserve the same content order.

## Delivery order

1. Complete Google login and account approval.
2. Rename the catalogue model to `track` and `topic` and remove content versions.
3. Expose only the current user's granted tracks and their topics.
4. Add track selection to the existing administrator page.
5. Protect topic content with server-side track-grant checks.
6. Connect the learner home and topic reader to the protected API.
7. Add future tracks one reviewed topic at a time.
