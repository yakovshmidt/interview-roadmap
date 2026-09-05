# Curriculum authoring guide

This guide is for manually maintaining the reviewed Algorithms curriculum before an
administrator content UI exists. The checked-in curriculum resources are the source of
truth for article text and learner-facing metadata.

The version-free layout below implements the current resource model accepted by ADR 0007.

## File layout

Each topic lives under:

```text
backend/src/main/resources/curriculum/<track-key>/<topic-key>/
  material.yaml
  article.md
  quiz.yaml        # optional
  outro.md         # optional
```

The track order lives in:

```text
backend/src/main/resources/curriculum/<track-key>/track.yaml
```

For Algorithms, the PostgreSQL catalogue seed and each manifest checksum live in:

```text
backend/src/main/resources/db/migration/V2__seed_algorithms_resource_catalogue.sql
```

## Add a topic

1. Choose stable lowercase kebab-case keys, for example `binary-search`.
2. Create `<topic-key>/article.md` and write the reviewed lesson.
3. Create `material.yaml` using the minimal template below.
4. Add the topic to `track.yaml` with the next unique position.
5. Before the database baseline, add the matching topic row to the V2 Algorithms catalogue seed,
   including the SHA-256 checksum of `material.yaml`. After the baseline, add the topic row and
   checksum in a new forward Flyway migration instead.
6. To make the topic available in the current frontend reader, add a `readingOnlyMaterial(...)`
   entry in `frontend/src/content/algorithms.ts`. Set its section and next-topic metadata, then
   update the previous topic's `next` link. Without this step, the roadmap intentionally shows
   the catalogue topic as **Reader coming soon**.

Database topics use `kind = MATERIAL` and may reference a parent section. A section uses
`kind = SECTION`, has no resource path or checksum, and exists only to organize child sections or
materials. Positions are unique among siblings; keep the visible hierarchy to three levels or fewer
unless a deeper structure is genuinely easier to navigate.
7. Run the verification commands before opening a PR.

Minimal `material.yaml`:

```yaml
schemaVersion: 1
id: material-binary-search
key: binary-search
title: Binary Search
summary: Find a value in a sorted search space by repeatedly discarding half of it.
articlePath: article.md
items: []
resources: []
```

`id` and `key` are stable identifiers. Do not rename them because a future persisted
progress model will use them to connect learner state to curriculum content. Every ID in a
topic bundle must be unique: the material ID, each problem, each resource, the quiz ID, and
every quiz-question ID share one namespace.

## Add practice problems

Add ordered entries under `items`. Use `REQUIRED` for work needed to complete the topic,
`RECOMMENDED` for worthwhile but non-essential work, and `OPTIONAL` for stretch practice.
The current reader groups problems by `Easy`, `Medium`, and `Hard`.

```yaml
items:
  - id: problem-binary-search
    type: PROBLEM
    position: 1
    requirement: REQUIRED
    sourceGroup: Easy
    provider: LEETCODE
    title: "704. Binary Search"
    url: https://leetcode.com/problems/binary-search/
    note: Optional author note shown below the problem.
```

Problem IDs must be unique across the complete topic bundle. Positions are positive integers
and determine learner order. Required work determines the completion percentage; recommended
work can be checked but does not currently change the required or optional totals.

## Add extra materials

Use `resources` for an external link that should appear as a separate learner checklist
item. Do not duplicate the same list in the Markdown article.

```yaml
resources:
  - id: resource-binary-search-pattern
    type: LINK
    position: 1
    requirement: OPTIONAL
    completionPolicy: MANUAL
    title: Binary Search Pattern
    url: https://example.com/binary-search
```

Use `REQUIRED` only when reading the link is necessary to finish the topic. Use `RECOMMENDED`
for a useful but non-essential reference, or `OPTIONAL` for stretch reading. Recommended work
can be checked but does not currently change the required or optional totals. For every normal
link, use `MANUAL` completion.

## Add a quiz

Create `quiz.yaml`, then add `quizPath: quiz.yaml` to `material.yaml`.

```yaml
schemaVersion: 1
id: quiz-binary-search
title: Binary Search knowledge check
completionPolicy: MANUAL_REVIEW
questions:
  - id: quiz-binary-search-complexity
    type: REVEAL
    prompt: What is the time complexity of binary search on a sorted array?
    answer: O(log N)
```

Quiz question IDs must be unique across the complete topic bundle. The current MVP uses
reveal-answer questions and marks them manually; it does not store attempts or scores.

## Change existing content

Update the current topic files in place. When `material.yaml` changes, update its SHA-256 value in
the catalogue migration and deploy the resource change with that metadata change. The update is
visible to every learner with the track. Git history provides review and rollback.

Before the database baseline, rebuild the disposable local database volume after changing the V2
seed. After the baseline, never modify an applied Flyway migration; use a new forward migration to
update the topic path or checksum.

## Update the manifest checksum

Run this from the repository root on macOS:

```bash
shasum -a 256 backend/src/main/resources/curriculum/algorithms/<topic-key>/material.yaml
```

Before the baseline, copy the 64-character digest into the matching `resource_sha256` entry in the
V2 seed. After the baseline, put it in a new forward migration that creates or updates the topic.
The curriculum tests verify that each catalogue checksum matches its manifest.

## Verify locally

```bash
cd backend
./gradlew spotlessCheck check bootJar
```

Then run the full app from the repository root:

```bash
docker compose up --build --wait
```

Open the topic in the browser, confirm article headings, problem order, resource checkboxes,
quiz behavior, and topic progress. Stop the stack when finished:

```bash
docker compose down
```

## Content review checklist

- [ ] Title, summary, and article are clear and technically correct.
- [ ] External URLs resolve and point to the intended resource.
- [ ] IDs are stable and unique across the entire topic bundle; positions are consecutive and
      intentional.
- [ ] Required, recommended, and optional work match the desired completion definition.
- [ ] Problems, resources, and quiz content are not duplicated in article Markdown.
- [ ] The manifest checksum and its V2 seed entry (pre-baseline) or forward migration
      (post-baseline) were updated together.
- [ ] Backend checks and browser review passed before the PR is opened.
