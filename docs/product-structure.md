# Product Structure

## Product decision

Blueprint combines a public career-community landing with a private interview-preparation
roadmap. Google login creates an account; it does not represent community acceptance or learning
access. A learner sees `My Roadmap` after an administrator grants at least one track.

This keeps the simplicity of Interviews.school without copying its single flat curriculum.

## Information architecture

```text
Public Blueprint landing
├── Community introduction
├── Consulting introduction
├── Apply to join (external form, later)
└── Login
    └── Google

My Roadmap (visible with at least one track grant)
└── Granted tracks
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

### Signed-in user without grants

- Sees the same public landing and account controls.
- Does not see `My Roadmap` or protected curriculum content.

### Learner with a track grant

- Sees only tracks granted by an administrator.
- Immediately sees all active topics in each granted track.
- Reads the current topic content and uses its problems, resources, and optional quiz.
- Keeps prototype completion state in the current browser.

### Administrator

- Sees every active track and topic without requiring grants for their own account.
- Opens `My Roadmap` to preview the learner experience.
- Reviews registered users.
- Grants or revokes complete tracks.
- Does not assemble weekly releases or learner-specific topic sequences.

## Public landing and learner roadmap

The public home remains a restrained Blueprint landing. `/roadmap` contains:

1. Short roadmap introduction and progress summary.
2. Granted tracks in global `position` order.
3. Topics within each track in hierarchical order.

A user without grants does not see the roadmap navigation. Direct access shows a clear empty state.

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

### Remaining root topics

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

1. Google login creates an active basic account without curriculum access.
2. An active track grant exposes every active topic in that track.
3. Topic content is not separately assigned, scheduled, or versioned.
4. A content update becomes current for every learner with the track.
5. Topic and track order are global, not individualized.
6. Direct URLs enforce the same backend grant check as the learner home.
7. Administrators may access every active track and topic without grants.

## Current routes

```text
/                              Public Blueprint landing
/login                         Login method selection
/roadmap                       Granted tracks, or every track for an administrator
/learn/:trackKey/topics/:topicKey   Protected topic reader
/admin/users                   Registered users and track grants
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

1. Separate the public Blueprint landing from `My Roadmap`.
2. Register Google users as active basic accounts.
3. Use track grants as the only learner curriculum entitlement.
4. Let administrators preview all active tracks.
5. Simplify the administrator page to registered users and track grants.
6. Organize Algorithms foundations and materials as a topic tree.
7. Add future tracks one reviewed topic at a time.
